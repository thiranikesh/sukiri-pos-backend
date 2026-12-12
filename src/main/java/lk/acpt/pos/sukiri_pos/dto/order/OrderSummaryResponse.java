package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lombok.Data;

@Data
public class OrderSummaryResponse {
    private Long id;
    private String billNo;
    private OrderType orderType;
    private OrderStatus status;
    private String tableName;
    private String customerName;
    private String customerPhone;
    private BigDecimal grandTotal;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
}
