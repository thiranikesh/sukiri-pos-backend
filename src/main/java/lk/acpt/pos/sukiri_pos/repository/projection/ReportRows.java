package lk.acpt.pos.sukiri_pos.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;

/** Rows returned by the report queries (JPQL constructor expressions). */
public final class ReportRows {

    private ReportRows() {
    }

    /** One PAID order with its money figures and COGS (Σ unit_cost × quantity). */
    public record OrderFigures(Long orderId, OrderType orderType, LocalDateTime paidAt, BigDecimal netSales,
            BigDecimal discounts, BigDecimal serviceCharge, BigDecimal deliveryFee, BigDecimal taxAmount,
            BigDecimal grandTotal, BigDecimal cogs) {
    }

    public record PaymentTotal(PaymentMethod method, Long count, BigDecimal amount) {
    }

    /** Item sales grouped by item (current name and code; prices are the line snapshots). */
    public record ItemTotal(Long itemId, String code, String name, String categoryName, Long quantity,
            BigDecimal grossSales, BigDecimal discounts, BigDecimal netSales, BigDecimal cogs) {
    }

    public record DiscountLine(String billNo, LocalDateTime paidAt, String itemName, int quantity,
            DiscountType discountType, BigDecimal discountValue, BigDecimal discountAmount, String reason,
            String userName) {
    }
}
