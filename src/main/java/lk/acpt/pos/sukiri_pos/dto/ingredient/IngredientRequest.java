package lk.acpt.pos.sukiri_pos.dto.ingredient;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.sukiri_pos.entity.enums.Unit;
import lombok.Data;

/** Ingredient details. The quantity is changed only through movements; see openingQuantity. */
@Data
public class IngredientRequest {
    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    private String name;

    @NotNull(message = "Unit is required")
    private Unit unit;

    @NotNull(message = "Reorder level is required")
    @PositiveOrZero(message = "Reorder level cannot be negative")
    @Digits(integer = 9, fraction = 3, message = "Reorder level may have at most 3 decimals")
    private BigDecimal reorderLevel;

    @NotNull(message = "Unit cost is required")
    @PositiveOrZero(message = "Unit cost cannot be negative")
    @Digits(integer = 10, fraction = 2, message = "Unit cost may have at most 2 decimals")
    private BigDecimal unitCost;

    @Size(max = 100, message = "Supplier must be at most 100 characters")
    private String supplier;

    private Boolean active = true;

    /** Create only: recorded as an ADJUSTMENT movement ("Opening stock"). Ignored on update. */
    @PositiveOrZero(message = "Opening quantity cannot be negative")
    @Digits(integer = 9, fraction = 3, message = "Opening quantity may have at most 3 decimals")
    private BigDecimal openingQuantity;
}
