package lk.acpt.pos.sukiri_pos.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;

/** Revenue and profit report (spec RPT-01..05). */
public record RevenueReportResponse(
        String period,
        LocalDate from,
        LocalDate to,
        LocalDate previousFrom,
        LocalDate previousTo,
        ReportSummary summary,
        ReportSummary previous,
        /** Change % per summary field against the previous period; null when the previous value is 0. */
        Map<String, BigDecimal> changes,
        /** HOUR for a single day, DAY otherwise. */
        String granularity,
        List<BreakdownRow> breakdown,
        List<TypeRow> byType,
        List<PaymentRow> byPayment) {

    /** label: "09:00" for hours, ISO date for days. Every hour/day is present, with zeros if empty. */
    public record BreakdownRow(String label, LocalDate date, Integer hour, long orders, BigDecimal netSales,
            BigDecimal cogs, BigDecimal grossProfit, BigDecimal marginPercent) {
    }

    public record TypeRow(OrderType orderType, long orders, BigDecimal netSales, BigDecimal grossProfit,
            BigDecimal marginPercent) {
    }

    public record PaymentRow(PaymentMethod method, long count, BigDecimal amount) {
    }
}
