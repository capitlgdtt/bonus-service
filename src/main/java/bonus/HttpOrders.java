package bonus;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

final class HttpOrders implements OrderSource {
    private static final BigDecimal MAX_TOTAL = new BigDecimal("999999999999.99");
    private final HttpClient client;
    private final URI base;
    private final Duration timeout;

    HttpOrders(URI base, Duration timeout) {
        this.base = base;
        this.timeout = timeout;
        client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    public Order get(String id) {
        var request = HttpRequest.newBuilder(base.resolve("/orders/" + id))
                .header("Accept", "application/json").timeout(timeout).GET().build();
        HttpResponse<byte[]> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Failure(503, "OrderUnavailable");
        } catch (IOException e) {
            throw new Failure(503, "OrderUnavailable");
        }
        if (response.statusCode() == 404) throw new Failure(404, "OrderNotFound");
        if (response.statusCode() != 200) throw new Failure(503, "OrderUnavailable");
        try {
            var json = Json.MAPPER.reader().with(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(response.body());
            var orderId = json.path("order_id");
            var userId = json.path("user_id");
            var total = json.path("total_amount");
            var bonuses = json.path("bonus_amount");
            var status = json.path("status");
            if (!id.equals(orderId.textValue()) || !Ledger.validId(userId.textValue())
                    || !total.isNumber() || !bonuses.isNumber() || !status.isTextual()) {
                throw new Failure(502, "InvalidOrderData");
            }
            BigDecimal price = total.decimalValue();
            BigDecimal paid = bonuses.decimalValue();
            if (price.signum() < 0 || price.compareTo(MAX_TOTAL) > 0
                    || paid.signum() < 0 || paid.compareTo(price) > 0
                    || price.stripTrailingZeros().scale() > 2 || paid.stripTrailingZeros().scale() > 0) {
                throw new Failure(502, "InvalidOrderData");
            }
            return new Order(id, userId.textValue(), price, paid, Status.valueOf(status.textValue()));
        } catch (IOException | IllegalArgumentException | NullPointerException e) {
            throw new Failure(502, "InvalidOrderData");
        }
    }
}
