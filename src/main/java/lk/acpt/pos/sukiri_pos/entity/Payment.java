package lk.acpt.pos.sukiri_pos.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentMethod method;

    /** Amount applied to the bill. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    /** Cash handed over by the customer (CASH only). */
    @Column(precision = 12, scale = 2)
    private BigDecimal tendered;

    @Column(precision = 12, scale = 2)
    private BigDecimal changeGiven;

    /** Card last 4 digits or transfer reference (CARD/ONLINE). */
    @Column(length = 50)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "received_by", nullable = false)
    private User receivedBy;
}
