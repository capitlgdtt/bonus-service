package bonus;

import org.junit.jupiter.api.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

final class TestHttp {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    static HttpRequest post(int port, String route, String op, String order, Long amount) {
        String body = """
                {"operationId":"%s","orderId":"%s"%s}
                """.formatted(op, order, amount == null ? "" : ",\"amount\":" + amount);
        return HttpRequest.newBuilder(uri(port, "/api/v1/bonus/" + route))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
    }

    static URI uri(int port, String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    static void expect(HttpRequest request, int status, String field, Object value) throws Exception {
        var response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        assertEquals(Json.MAPPER.valueToTree(value), Json.MAPPER.readTree(response.body()).get(field));
    }

    static void balance(int port, long value) throws Exception {
        expect(HttpRequest.newBuilder(uri(port, "/api/v1/users/u1/bonuses/balance")).build(),
                200, "balance", value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE
                        ? (Object) Integer.valueOf((int) value) : Long.valueOf(value));
    }
}
