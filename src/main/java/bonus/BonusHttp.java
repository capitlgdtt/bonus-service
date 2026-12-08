package bonus;

import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.*;
import static bonus.Ledger.Kind.*;

final class BonusHttp implements AutoCloseable {
    private final Ledger ledger;
    private final HttpServer server;
    private final ExecutorService executor = Executors.newFixedThreadPool(8);

    BonusHttp(InetSocketAddress address, Ledger ledger) throws IOException {
        this.ledger = ledger;
        server = HttpServer.create(address, 0);
        server.setExecutor(executor);
        server.createContext("/", this::handle);
        server.start();
    }

    int port() { return server.getAddress().getPort(); }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                respond(exchange, 200, dispatch(exchange));
            } catch (Failure e) {
                respond(exchange, e.status, Map.of("code", e.getMessage()));
            } catch (ArithmeticException e) {
                respond(exchange, 409, Map.of("code", "BalanceOutOfRange"));
            }
        }
    }

    private Object dispatch(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.matches("/api/v1/users/[a-zA-Z0-9_-]{1,128}/bonuses/balance")) {
            requireMethod(exchange, "GET");
            String user = path.split("/")[4];
            return Map.of("userId", user, "balance", ledger.balance(user));
        }
        var kind = switch (path) {
            case "/api/v1/bonus/accruals" -> ACCRUAL;
            case "/api/v1/bonus/redemptions" -> REDEMPTION;
            case "/api/v1/bonus/refunds" -> REFUND;
            default -> throw new Failure(404, "RouteNotFound");
        };
        requireMethod(exchange, "POST");
        var body = exchange.getRequestBody().readNBytes(8193);
        if (body.length > 8192) throw new Failure(413, "RequestTooLarge");
        Ledger.Request request;
        try {
            var json = Json.MAPPER.readTree(body);
            if (json == null || !json.path("operationId").isTextual() || !json.path("orderId").isTextual()
                    || (json.hasNonNull("amount") && !json.path("amount").isIntegralNumber())) {
                throw new Failure(400, "InvalidRequest");
            }
            request = Json.MAPPER.treeToValue(json, Ledger.Request.class);
        } catch (IOException e) {
            throw new Failure(400, "InvalidRequest");
        }
        var result = ledger.apply(kind, request);
        return kind == REDEMPTION ? result : Map.of(
                "operationId", result.operationId(), "orderId", result.orderId());
    }

    private static void requireMethod(HttpExchange exchange, String method) {
        if (!method.equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", method);
            throw new Failure(405, "MethodNotAllowed");
        }
    }

    private static void respond(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = Json.MAPPER.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
