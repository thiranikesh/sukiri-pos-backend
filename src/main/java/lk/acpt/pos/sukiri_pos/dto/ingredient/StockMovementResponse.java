package lk.acpt.pos.sukiri_pos.dto.ingredient;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StockMovementResponse {
    private Long id;
    private Long ingredientId;
    private MovementType type;
    private BigDecimal quantityChange;
    private BigDecimal quantityAfter;
    private BigDecimal unitCost;
    private String note;
    private String createdByName;
    private LocalDateTime createdAt;
    /** The ingredient after the movement; only set in the response to POST .../movements. */
    private IngredientResponse ingredient;
}
