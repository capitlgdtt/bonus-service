package bonus;

import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;

public final class Main {
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var orders = URI.create(System.getenv().getOrDefault("ORDER_BASE_URL", "http://localhost:8081"));
        var server = new BonusHttp(new InetSocketAddress("127.0.0.1", port),
                new Ledger(new HttpOrders(orders, Duration.ofSeconds(2))));
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        System.out.println("Bonus Service listening on http://127.0.0.1:" + server.port());
    }
}
