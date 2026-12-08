package bonus;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

final class FakeOrders implements AutoCloseable {
    private record Reply(int status, String body, long delay) {}
    private final ConcurrentMap<String, Reply> replies = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final HttpServer server;
    final AtomicInteger calls = new AtomicInteger();

    FakeOrders() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(executor);
        server.createContext("/", exchange -> {
            try (exchange) {
                calls.incrementAndGet();
                var reply = exchange.getRequestMethod().equals("GET")
                        && "application/json".equals(exchange.getRequestHeaders().getFirst("Accept"))
                        ? replies.get(exchange.getRequestURI().getPath()) : null;
                if (reply == null) reply = new Reply(404, "", 0);
                Thread.sleep(reply.delay());
                byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(reply.status(), bytes.length);
                exchange.getResponseBody().write(bytes);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        server.start();
    }

    URI base() { return TestHttp.uri(server.getAddress().getPort(), "/"); }

    void reply(String id, int status, String body, long delay) {
        replies.put("/orders/" + id, new Reply(status, body, delay));
    }

    void order(String id, String status, String total, String paid) {
        reply(id, 200, """
                {"order_id":"%s","user_id":"u1","total_amount":%s,"bonus_amount":%s,"status":"%s"}
                """.formatted(id, total, paid, status), 0);
    }

    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
