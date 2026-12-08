package bonus;

import org.junit.jupiter.api.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ContractTest {
    private FakeOrders stub;
    private HttpOrders orders;

    @BeforeEach void start() throws Exception {
        stub = new FakeOrders();
        orders = new HttpOrders(stub.base(), Duration.ofSeconds(2));
    }

    @AfterEach void stop() { stub.close(); }

    @Test void c1_snakeCaseAndExactDecimals() {
        stub.order("o1", "COMPLETED", "999.99", "100");
        var order = orders.get("o1");
        assertEquals(new OrderSource.Order("o1", "u1", new BigDecimal("999.99"),
                new BigDecimal("100"), OrderSource.Status.COMPLETED), order);
    }

    @Test void c2_missingAndNullStatus() {
        for (String suffix : new String[]{"", ",\"status\":null"}) {
            stub.reply("o1", 200, """
                    {"order_id":"o1","user_id":"u1","total_amount":100,"bonus_amount":0
                    """ + suffix + "}", 0);
            rejects(502, "InvalidOrderData");
        }
    }

    @Test void c3_unknownOrder() { rejects(404, "OrderNotFound"); }

    @Test void c4_unavailableAndTimeout() {
        stub.reply("o1", 503, "", 0);
        rejects(503, "OrderUnavailable");
        stub.reply("o1", 200, "{}", 1000);
        orders = new HttpOrders(stub.base(), Duration.ofMillis(200));
        rejects(503, "OrderUnavailable");
    }

    @Test void c5_unknownStatusAndInvalidBonusAmount() {
        stub.order("o1", "UNKNOWN", "100", "0");
        rejects(502, "InvalidOrderData");
        stub.order("o1", "COMPLETED", "100", "101");
        rejects(502, "InvalidOrderData");
    }

    private void rejects(int status, String code) {
        var error = assertThrows(Failure.class, () -> orders.get("o1"));
        assertEquals(status, error.status);
        assertEquals(code, error.getMessage());
    }
}
