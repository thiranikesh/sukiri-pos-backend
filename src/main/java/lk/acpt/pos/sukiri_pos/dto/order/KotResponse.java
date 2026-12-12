package lk.acpt.pos.sukiri_pos.dto.order;

import java.time.LocalDateTime;
import java.util.List;

import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Data for one kitchen ticket: only the quantities not sent before (spec ORD-07). */
@Data
public class KotResponse {
    private Long orderId;
    private String billNo;
    private OrderType orderType;
    private String tableName;
    private int kotNumber;
    private String printedByName;
    private LocalDateTime printedAt;
    private List<KotLine> lines;
    /** The updated order, so the POS can refresh without another request. */
    private OrderResponse order;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KotLine {
        private String itemName;
        private int quantity;
        private String note;
    }
}
