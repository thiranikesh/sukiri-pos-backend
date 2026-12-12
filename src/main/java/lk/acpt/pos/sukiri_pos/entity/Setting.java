package lk.acpt.pos.sukiri_pos.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Hotel settings: a single row (spec §4.11). Orders copy the rates they use. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "settings")
public class Setting extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String hotelName;

    @Column(length = 255)
    private String address;

    @Column(length = 30)
    private String phone;

    @Column(length = 50)
    private String taxRegistrationNo;

    @Column(nullable = false, length = 20)
    private String taxName = "VAT";

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal serviceChargeRate = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal defaultDeliveryFee = BigDecimal.ZERO;

    @Column(length = 255)
    private String billFooter;
}
