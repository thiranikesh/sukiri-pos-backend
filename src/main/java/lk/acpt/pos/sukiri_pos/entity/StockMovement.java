package lk.acpt.pos.sukiri_pos.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lk.acpt.pos.sukiri_pos.entity.enums.MovementType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One change to an ingredient's quantity (spec STK-02/03). Never updated or deleted. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "stock_movements", indexes = @Index(name = "idx_movement_ingredient_created",
        columnList = "ingredient_id, createdAt"))
public class StockMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingredient_id", nullable = false)
    private Ingredient ingredient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private MovementType type;

    /** Signed: + in, − out. For ADJUSTMENT, the difference to the counted quantity. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityChange;

    @Column(name = "qty_after", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityAfter;

    /** PURCHASE only. */
    @Column(precision = 12, scale = 2)
    private BigDecimal unitCost;

    @Column(length = 255)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;
}
