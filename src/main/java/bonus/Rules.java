package bonus;

import java.math.BigDecimal;

final class Rules {
    static long accrual(BigDecimal total, BigDecimal bonuses) {
        return total.subtract(bonuses).multiply(new BigDecimal("0.05")).setScale(0, java.math.RoundingMode.FLOOR).longValueExact();
    }

}
