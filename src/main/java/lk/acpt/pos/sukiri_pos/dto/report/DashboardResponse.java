package lk.acpt.pos.sukiri_pos.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Admin home page figures (spec §4.10.4). */
public record DashboardResponse(LocalDate date, ReportSummary today, ReportSummary yesterday,
        List<DayRow> last7Days, List<TopItem> topItemsToday, long openOrders, long lowStockCount) {

    public record DayRow(LocalDate date, long orders, BigDecimal netSales, BigDecimal grossProfit) {
    }

    public record TopItem(String name, long quantity, BigDecimal netSales) {
    }
}
