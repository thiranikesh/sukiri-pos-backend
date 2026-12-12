package lk.acpt.pos.sukiri_pos.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lk.acpt.pos.sukiri_pos.dto.report.CsvFile;
import lk.acpt.pos.sukiri_pos.dto.report.DashboardResponse;
import lk.acpt.pos.sukiri_pos.dto.report.DiscountReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.ItemSalesReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.LowStockReportResponse;
import lk.acpt.pos.sukiri_pos.dto.report.RevenueReportResponse;
import lk.acpt.pos.sukiri_pos.service.ReportService;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.DateRange;
import lk.acpt.pos.sukiri_pos.util.DateRangeUtil.Period;
import lombok.RequiredArgsConstructor;

/**
 * Admin-only reports (SecurityConfig). Every date-based report takes the same parameters:
 * period=DAILY|WEEKLY|MONTHLY|CUSTOM, date (end date, default today), from/to (CUSTOM).
 * Without a period, from/to means CUSTOM, otherwise DAILY.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return reportService.dashboard();
    }

    @GetMapping("/revenue")
    public RevenueReportResponse revenue(@RequestParam(required = false) Period period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.revenue(effective(period, from, to), range(period, date, from, to));
    }

    @GetMapping("/item-sales")
    public ItemSalesReportResponse itemSales(@RequestParam(required = false) Period period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.itemSales(range(period, date, from, to));
    }

    @GetMapping("/discounts")
    public DiscountReportResponse discounts(@RequestParam(required = false) Period period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.discounts(range(period, date, from, to));
    }

    @GetMapping("/low-stock")
    public LowStockReportResponse lowStock() {
        return reportService.lowStock();
    }

    @GetMapping("/{name}/csv")
    public ResponseEntity<byte[]> csv(@PathVariable String name, @RequestParam(required = false) Period period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        CsvFile file = reportService.exportCsv(name, effective(period, from, to), range(period, date, from, to));
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.filename()).build().toString())
                .body(file.content());
    }

    private static Period effective(Period period, LocalDate from, LocalDate to) {
        return period != null ? period : (from != null || to != null ? Period.CUSTOM : Period.DAILY);
    }

    private static DateRange range(Period period, LocalDate date, LocalDate from, LocalDate to) {
        return DateRangeUtil.resolve(period, date, from, to, LocalDate.now());
    }
}
