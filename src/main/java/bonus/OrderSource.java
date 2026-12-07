package bonus;

import java.math.BigDecimal;

interface OrderSource {
    Order get(String id);

    enum Status { CREATED, COMPLETED, REFUNDED }

    record Order(String orderId, String userId, BigDecimal totalAmount,
                 BigDecimal bonusAmount, Status status) {}
}
