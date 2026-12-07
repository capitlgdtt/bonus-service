package bonus;

import java.math.BigDecimal;

final class Rules {
    private static final BigDecimal ACCRUAL_RATE = new BigDecimal("0.05");
    static long accrual(BigDecimal total, BigDecimal bonuses) {
        return total.subtract(bonuses).multiply(ACCRUAL_RATE).setScale(0, java.math.RoundingMode.FLOOR).longValueExact();
    }

}
