package lk.acpt.pos.sukiri_pos.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** All money is BigDecimal, 2 decimals, HALF_UP (spec §6.1). */
public final class MoneyUtil {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

    private MoneyUtil() {
    }

    /** Null-safe: null becomes 0.00. */
    public static BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** amount × percent / 100, rounded to 2 decimals. */
    public static BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return scale(nz(amount).multiply(nz(percent)).divide(HUNDRED, 10, ROUNDING));
    }

    /** (revenue − cost) / revenue × 100 with 2 decimals, or null when revenue is 0. */
    public static BigDecimal marginPercent(BigDecimal revenue, BigDecimal cost) {
        if (revenue == null || revenue.signum() == 0) {
            return null;
        }
        return revenue.subtract(nz(cost)).multiply(HUNDRED).divide(revenue, SCALE, ROUNDING);
    }
}
