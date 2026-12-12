package lk.acpt.pos.sukiri_pos.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lk.acpt.pos.sukiri_pos.entity.enums.Unit;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A stocked ingredient (spec STK-01). The quantity changes only through {@link StockMovement}s,
 * saved in the same transaction (spec §6.4).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ingredients")
public class Ingredient extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private Unit unit;

    @Column(name = "current_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal currentQuantity = BigDecimal.ZERO.setScale(3);

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal reorderLevel = BigDecimal.ZERO.setScale(3);

    /** Rs. per unit; updated by each PURCHASE (STK-05). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost = BigDecimal.ZERO.setScale(2);

    @Column(length = 100)
    private String supplier;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private Long version;

    public boolean isLowStock() {
        return currentQuantity.compareTo(reorderLevel) <= 0;
    }

    public boolean isOutOfStock() {
        return currentQuantity.signum() == 0;
    }
}
