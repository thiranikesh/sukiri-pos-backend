package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;
import lombok.Data;

@Data
public class OrderLineUpdateRequest {
    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be between 1 and 999")
    @Max(value = 999, message = "Quantity must be between 1 and 999")
    private Integer quantity;

    @Size(max = 150, message = "Note must be at most 150 characters")
    private String note;

    @NotNull(message = "Discount type is required")
    private DiscountType discountType = DiscountType.NONE;

    @PositiveOrZero(message = "Discount cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Discount may have at most 2 decimals")
    private BigDecimal discountValue;

    @Size(max = 255)
    private String discountReason;

    /** Required when lowering the quantity below what was already sent to the kitchen (ORD-04). */
    @Size(max = 255)
    private String reason;
}
