package lk.acpt.pos.sukiri_pos.service;

import lk.acpt.pos.sukiri_pos.dto.report.CsvFile;
import lk.acpt.pos.sukiri_pos.dto.report.DashboardResponse;
import lk.acpt.pos.sukiri_pos.dto.report.DiscountReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.ItemSalesReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.LowStockReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.RevenueReportResponse;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.DateRange;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.Period;

public interface ReportService {

    DashboardResponse dashboard();

    RevenueReportResponse revenue(Period period, DateRange range);

    ItemSalesReportResponse itemSales(DateRange range);

    DiscountReportResponse discounts(DateRange range);

    LowStockReportResponse lowStock();

    /** name: revenue, item-sales, discounts or low-stock. */
    CsvFile exportCsv(String name, Period period, DateRange range);
}
