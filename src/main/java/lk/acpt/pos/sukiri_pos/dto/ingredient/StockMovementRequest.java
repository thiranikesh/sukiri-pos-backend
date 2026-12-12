package lk.acpt.pos.sukiri_pos.dto.ingredient;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;
import lombok.Data;

/**
 * quantity: the amount received/issued/wasted (must be > 0), or for ADJUSTMENT the counted
 * quantity (may be 0). unitCost is required for PURCHASE.
 */
@Data
public class StockMovementRequest {
    @NotNull(message = "Movement type is required")
    private MovementType type;

    @NotNull(message = "Quantity is required")
    @PositiveOrZero(message = "Quantity cannot be negative")
    @Digits(integer = 9, fraction = 3, message = "Quantity may have at most 3 decimals")
    private BigDecimal quantity;

    @PositiveOrZero(message = "Unit cost cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Unit cost may have at most 2 decimals")
    private BigDecimal unitCost;

    @Size(max = 255, message = "Note must be at most 255 characters")
    private String note;
}
