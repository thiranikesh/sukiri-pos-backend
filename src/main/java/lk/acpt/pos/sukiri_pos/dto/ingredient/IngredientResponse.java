package lk.acpt.pos.sukiri_pos.dto.ingredient;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

import lk.acpt.pos.sukiri_pos.entity.enums.Unit;
import lombok.Data;

/** Cashiers get this without unitCost and stockValue (null fields are left out). */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IngredientResponse {
    private Long id;
    private String name;
    private Unit unit;
    private BigDecimal currentQuantity;
    private BigDecimal reorderLevel;
    private BigDecimal unitCost;
    private BigDecimal stockValue;
    private String supplier;
    private boolean active;
    /** OK, LOW or OUT (spec STK-07). */
    private String stockStatus;
    private LocalDateTime updatedAt;
}
