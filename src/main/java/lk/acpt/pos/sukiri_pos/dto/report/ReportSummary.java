package lk.acpt.pos.sukiri_pos.dto.report;

import java.math.BigDecimal;

/** Summary figures for a period (spec RPT-01, formulas §6.3). marginPercent is null when net sales are 0. */
public record ReportSummary(
        long orders,
        BigDecimal grossSales,
        BigDecimal discounts,
        BigDecimal netSales,
        BigDecimal serviceCharge,
        BigDecimal deliveryFees,
        BigDecimal taxCollected,
        BigDecimal totalCollected,
        BigDecimal cogs,
        BigDecimal grossProfit,
        BigDecimal marginPercent,
        BigDecimal averageOrderValue) {
}
