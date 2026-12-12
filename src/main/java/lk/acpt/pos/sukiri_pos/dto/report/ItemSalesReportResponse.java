package lk.acpt.pos.sukiri_pos.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Item sales and margin (spec RPT-06). */
public record ItemSalesReportResponse(LocalDate from, LocalDate to, List<Row> rows, Row totals) {

    /** topByQuantity / topByProfit mark the top 10 rows for highlighting. */
    public record Row(Long itemId, String code, String name, String categoryName, long quantity,
            BigDecimal grossSales, BigDecimal discounts, BigDecimal netSales, BigDecimal cogs,
            BigDecimal grossProfit, BigDecimal marginPercent, boolean topByQuantity, boolean topByProfit) {
    }
}
