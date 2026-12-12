package lk.acpt.pos.sukiri_pos.dto.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;

/** Discounts given (spec RPT-07): totals, grouped by item and by user, and every discounted line. */
public record DiscountReportResponse(LocalDate from, LocalDate to, long discountedLines, BigDecimal totalDiscount,
        List<Group> byItem, List<Group> byUser, List<Line> lines) {

    public record Group(String name, long lines, BigDecimal amount) {
    }

    public record Line(String billNo, LocalDateTime paidAt, String itemName, int quantity, DiscountType discountType,
            BigDecimal discountValue, BigDecimal discountAmount, String reason, String userName) {
    }
}
