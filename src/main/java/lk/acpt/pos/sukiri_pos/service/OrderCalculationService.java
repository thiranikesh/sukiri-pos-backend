package lk.acpt.pos.sukiri_pos.service;

import java.math.BigDecimal;

import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;

/** Pure order arithmetic (spec §6.1). Holds no state and does no I/O. */
public interface OrderCalculationService {

    /** Recalculates every line and all order totals from prices, quantities, discounts and the order's rates. */
    void recalculate(Order order);

    /** The rupee discount for a line; throws if it is invalid (negative, over 100%, or above the subtotal). */
    BigDecimal discountAmount(BigDecimal lineSubtotal, DiscountType type, BigDecimal value);
}
