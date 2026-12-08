package bonus;

import org.junit.jupiter.api.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static bonus.TestHttp.*;

class ApiTest {
    private BonusHttp server;

    @BeforeEach void start() throws Exception {
        var ledger = new Ledger(id -> new OrderSource.Order(id, "u1",
                new BigDecimal(id.equals("o1") ? "20000" : "1000"), BigDecimal.ZERO,
                id.equals("o1") ? OrderSource.Status.COMPLETED : OrderSource.Status.CREATED));
        server = new BonusHttp(new InetSocketAddress("127.0.0.1", 0), ledger);
    }

    @AfterEach void stop() { server.close(); }

    @Test void a1_newBalance() throws Exception { balance(server.port(), 0); }

    @Test void a2_accrual() throws Exception {
        expect(post(server.port(), "accruals", "op1", "o1", null), 200, "operationId", "op1");
        balance(server.port(), 1000);
    }

    @Test void a3_replayAndConflict() throws Exception {
        a2_accrual();
        expect(post(server.port(), "accruals", "op1", "o1", null), 200, "orderId", "o1");
        expect(post(server.port(), "redemptions", "op1", "o2", 10L), 409, "code", "OperationConflict");
        balance(server.port(), 1000);
    }

    @Test void a4_aboveCap() throws Exception {
        a2_accrual();
        expect(post(server.port(), "redemptions", "op2", "o2", 301L), 409, "code", "BonusLimitExceeded");
        balance(server.port(), 1000);
    }

    @Test void a5_nonPositiveAndInsufficient() throws Exception {
        for (long amount : new long[]{0, -1}) {
            expect(post(server.port(), "redemptions", "op2", "o2", amount), 400, "code", "InvalidAmount");
        }
        expect(post(server.port(), "redemptions", "op2", "o2", 1L), 409, "code", "InsufficientBalance");
        balance(server.port(), 0);
    }
}
