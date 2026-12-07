package bonus;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest {
    @Test void u1_fivePercent() {
        assertEquals(50, Rules.accrual(new BigDecimal("1000"), BigDecimal.ZERO));
    }

    @Test void u2_roundDown() {
        assertEquals(49, Rules.accrual(new BigDecimal("999.99"), BigDecimal.ZERO));
        assertEquals(0, Rules.accrual(new BigDecimal("19.99"), BigDecimal.ZERO));
        assertEquals(101, Rules.accrual(new BigDecimal("2039.80"), BigDecimal.ZERO));
    }

    @Test void u3_excludeBonusPayment() {
        assertEquals(35, Rules.accrual(new BigDecimal("1000"), new BigDecimal("300")));
    }

    @Test void u4_exactLimitAndOneAbove() {
        assertTrue(Rules.withinLimit(new BigDecimal("1000"), 300));
        assertFalse(Rules.withinLimit(new BigDecimal("1000"), 301));
    }
}
