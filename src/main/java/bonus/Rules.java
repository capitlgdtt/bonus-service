package bonus;

import java.math.BigDecimal;

final class Rules {
    private static final BigDecimal ACCRUAL_RATE = new BigDecimal("0.05");
    private static final BigDecimal REDEMPTION_CAP = new BigDecimal("0.30");
    static long accrual(BigDecimal total, BigDecimal bonuses) {
        return total.subtract(bonuses).multiply(ACCRUAL_RATE).setScale(0, java.math.RoundingMode.FLOOR).longValueExact();
    }

    static boolean withinLimit(BigDecimal total, long amount) {
        return total.multiply(REDEMPTION_CAP).compareTo(BigDecimal.valueOf(amount)) >= 0;
    }
}

