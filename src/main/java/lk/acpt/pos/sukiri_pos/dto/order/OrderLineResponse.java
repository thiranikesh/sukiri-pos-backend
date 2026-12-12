package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;

import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;
import lombok.Data;

@Data
public class OrderLineResponse {
    private Long id;
    private Long itemId;
    private String itemName;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal lineSubtotal;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal discountAmount;
    private String discountReason;
    private String discountByName;
    private BigDecimal lineTotal;
    private String note;
    private int kotSentQty;
    private int unsentQty;
}
