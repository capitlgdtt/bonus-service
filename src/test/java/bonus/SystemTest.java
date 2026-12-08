package bonus;

import org.junit.jupiter.api.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import static bonus.TestHttp.*;

class SystemTest {
    private FakeOrders stub;
    private BonusHttp server;
    private int port;

    @BeforeEach void start() throws Exception {
        stub = new FakeOrders();
        stub.order("o1", "COMPLETED", "2000", "0");
        stub.order("o2", "CREATED", "1000", "0");
        server = new BonusHttp(new InetSocketAddress("127.0.0.1", 0),
                new Ledger(new HttpOrders(stub.base(), Duration.ofSeconds(2))));
        port = server.port();
    }

    @AfterEach void stop() {
        server.close();
        stub.close();
    }

    @Test void s1_earnAndSpendOnNextOrder() throws Exception {
        earn();
        var debit = post(port, "redemptions", "op2", "o2", 100L);
        expect(debit, 200, "amount", 100);
        expect(debit, 200, "operationId", "op2");
        expect(post(port, "redemptions", "new", "o2", 100L), 409, "code", "OrderAlreadyProcessed");
        assertEquals(3, stub.calls.get());
        balance(port, 0);
    }

    @Test void s2_refundOnce() throws Exception {
        earn();
        stub.order("o1", "REFUNDED", "2000", "0");
        expect(post(port, "refunds", "op2", "o1", null), 200, "operationId", "op2");
        expect(post(port, "refunds", "op3", "o1", null), 200, "operationId", "op3");
        balance(port, 0);
    }

    @Test void s3_retryAfterUpstreamFailure() throws Exception {
        stub.reply("o1", 503, "", 0);
        expect(post(port, "accruals", "op1", "o1", null), 503, "code", "OrderUnavailable");
        balance(port, 0);
        stub.order("o1", "COMPLETED", "2000", "0");
        earn();
    }

    @Test void s4_concurrentReplays() throws Exception {
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(8)) {
            var results = IntStream.range(0, 8).mapToObj(i -> pool.submit(() -> {
                start.await();
                expect(post(port, "accruals", "op1", "o1", null), 200, "operationId", "op1");
                return null;
            })).toList();
            start.countDown();
            for (var result : results) result.get(10, TimeUnit.SECONDS);
        }
        balance(port, 100);
        assertEquals(1, stub.calls.get());
    }

    @Test void s5_refundSpentBonuses() throws Exception {
        s1_earnAndSpendOnNextOrder();
        stub.order("o1", "REFUNDED", "2000", "0");
        expect(post(port, "refunds", "op3", "o1", null), 200, "operationId", "op3");
        balance(port, -100);
    }

    private void earn() throws Exception {
        expect(post(port, "accruals", "op1", "o1", null), 200, "operationId", "op1");
        balance(port, 100);
    }
}
