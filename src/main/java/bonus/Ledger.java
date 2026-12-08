package bonus;

import java.util.HashMap;
import java.util.Map;
import static bonus.OrderSource.Status.*;

final class Ledger {
    enum Kind { ACCRUAL, REDEMPTION, REFUND }
    record Request(String operationId, String orderId, Long amount) {}
    record Result(String operationId, String orderId, long amount) {}
    record Entry(Kind kind, Request request, Result result) {}
    record OrderState(long earned, boolean redeemed, boolean refunded) {}

    private final OrderSource orders;
    private final Map<String, Long> balances = new HashMap<>();
    private final Map<String, Entry> journal = new HashMap<>();
    private final Map<String, OrderState> states = new HashMap<>();

    Ledger(OrderSource orders) {
        this.orders = orders;
    }

    synchronized long balance(String user) {
        return balances.getOrDefault(user, 0L);
    }

    synchronized Result apply(Kind kind, Request request) {
        if (request == null || !validId(request.operationId()) || !validId(request.orderId())
                || (kind != Kind.REDEMPTION && request.amount() != null)) {
            throw new Failure(400, "InvalidRequest");
        }
        Entry previous = journal.get(request.operationId());
        if (previous != null) {
            if (previous.kind() != kind || !previous.request().equals(request)) {
                throw new Failure(409, "OperationConflict");
            }
            return previous.result();
        }
        if (kind == Kind.REDEMPTION && (request.amount() == null || request.amount() <= 0)) {
            throw new Failure(400, "InvalidAmount");
        }

        var order = orders.get(request.orderId());
        var state = states.get(request.orderId());
        long current = balance(order.userId());
        long delta;
        OrderState next;
        switch (kind) {
            case ACCRUAL -> {
                if (order.status() != COMPLETED) throw new Failure(409, "OrderNotCompleted");
                if (state != null && (state.earned() >= 0 || state.refunded())) {
                    throw new Failure(409, "AlreadyAccruedOrRefunded");
                }
                delta = Rules.accrual(order.totalAmount(), order.bonusAmount());
                next = new OrderState(delta, state != null && state.redeemed(), false);
            }
            case REDEMPTION -> {
                if (order.status() != CREATED) throw new Failure(409, "OrderNotCreated");
                if (state != null) throw new Failure(409, "OrderAlreadyProcessed");
                long amount = request.amount();
                if (!Rules.withinLimit(order.totalAmount(), amount)) {
                    throw new Failure(409, "BonusLimitExceeded");
                }
                if (amount > current) throw new Failure(409, "InsufficientBalance");
                delta = -amount;
                next = new OrderState(-1, true, false);
            }
            case REFUND -> {
                if (order.status() != REFUNDED) throw new Failure(409, "OrderNotRefunded");
                delta = state == null || state.refunded() ? 0 : -Math.max(0, state.earned());
                next = new OrderState(state == null ? -1 : state.earned(),
                        state != null && state.redeemed(), true);
            }
            default -> throw new AssertionError(kind);
        }
        long updated = Math.addExact(current, delta);
        var result = new Result(request.operationId(), request.orderId(), Math.abs(delta));
        balances.put(order.userId(), updated);
        states.put(request.orderId(), next);
        journal.put(request.operationId(), new Entry(kind, request, result));
        return result;
    }

    static boolean validId(String id) {
        return id != null && id.matches("[a-zA-Z0-9_-]{1,128}");
    }
}
