package lk.acpt.pos.sukiri_pos.dto.report;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lk.acpt.pos.sukiri_pos.entity.enums.Unit;

/** Low ingredient stock (spec RPT-10..12). */
public record LowStockReportResponse(LocalDateTime generatedAt, long outCount, long lowCount,
        BigDecimal totalEstimatedCost, List<Row> rows) {

    public record Row(Long ingredientId, String name, Unit unit, String status, BigDecimal currentQuantity,
            BigDecimal reorderLevel, BigDecimal shortfall, BigDecimal suggestedOrderQuantity, BigDecimal unitCost,
            BigDecimal estimatedCost, String supplier, LocalDateTime lastPurchaseAt) {
    }
}
