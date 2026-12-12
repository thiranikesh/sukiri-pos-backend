package lk.acpt.pos.sukiri_pos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.OrderLine;
import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.service.impl.OrderCalculationServiceImpl;

class OrderCalculationServiceImplTest {

    private final OrderCalculationService calc = new OrderCalculationServiceImpl();

    private static OrderLine line(String price, int qty, DiscountType type, String value) {
        OrderLine l = new OrderLine();
        l.setUnitPrice(new BigDecimal(price));
        l.setUnitCost(BigDecimal.ZERO);
        l.setQuantity(qty);
        l.setDiscountType(type);
        l.setDiscountValue(new BigDecimal(value));
        return l;
    }

    private static Order order(OrderType type, String serviceRate, String taxRate, String deliveryFee) {
        Order o = new Order();
        o.setOrderType(type);
        o.setServiceChargeRate(new BigDecimal(serviceRate));
        o.setTaxRate(new BigDecimal(taxRate));
        o.setDeliveryFee(new BigDecimal(deliveryFee));
        return o;
    }

    @Test
    void specWorkedExampleDineIn() {
        // spec §6.1: dine-in, service charge 10%, VAT 18%
        Order o = order(OrderType.DINE_IN, "10", "18", "0");
        o.addLine(line("950.00", 2, DiscountType.PERCENT, "10"));
        o.addLine(line("800.00", 1, DiscountType.NONE, "0"));
        o.addLine(line("250.00", 2, DiscountType.NONE, "0"));

        calc.recalculate(o);

        assertThat(o.getLines().get(0).getDiscountAmount()).isEqualByComparingTo("190.00");
        assertThat(o.getLines().get(0).getLineTotal()).isEqualByComparingTo("1710.00");
        assertThat(o.getSubtotal()).isEqualByComparingTo("3010.00");
        assertThat(o.getDiscountTotal()).isEqualByComparingTo("190.00");
        assertThat(o.getServiceCharge()).isEqualByComparingTo("301.00");
        assertThat(o.getTaxAmount()).isEqualByComparingTo("595.98");
        assertThat(o.getGrandTotal()).isEqualByComparingTo("3906.98");
    }

    @Test
    void deliveryAddsFeeButNoServiceCharge() {
        Order o = order(OrderType.DELIVERY, "10", "18", "250");
        o.addLine(line("1000.00", 1, DiscountType.FIXED, "100"));

        calc.recalculate(o);

        assertThat(o.getSubtotal()).isEqualByComparingTo("900.00");
        assertThat(o.getServiceCharge()).isEqualByComparingTo("0");
        assertThat(o.getDeliveryFee()).isEqualByComparingTo("250.00");
        assertThat(o.getTaxAmount()).isEqualByComparingTo("207.00"); // (900 + 250) x 18%
        assertThat(o.getGrandTotal()).isEqualByComparingTo("1357.00");
    }

    @Test
    void takeawayIgnoresServiceChargeAndDeliveryFee() {
        Order o = order(OrderType.TAKEAWAY, "10", "0", "250");
        o.addLine(line("650.00", 3, DiscountType.NONE, "0"));
        calc.recalculate(o);
        assertThat(o.getGrandTotal()).isEqualByComparingTo("1950.00");
    }

    @Test
    void hundredPercentDiscountMakesLineFree() {
        Order o = order(OrderType.TAKEAWAY, "0", "0", "0");
        o.addLine(line("950.00", 1, DiscountType.PERCENT, "100"));
        calc.recalculate(o);
        assertThat(o.getLines().get(0).getLineTotal()).isEqualByComparingTo("0.00");
    }

    @Test
    void fixedDiscountAboveSubtotalIsRejected() {
        assertThatThrownBy(() -> calc.discountAmount(new BigDecimal("500.00"), DiscountType.FIXED, new BigDecimal("500.01")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void percentAboveHundredIsRejected() {
        assertThatThrownBy(() -> calc.discountAmount(new BigDecimal("500.00"), DiscountType.PERCENT, new BigDecimal("101")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void roundingIsHalfUp() {
        // 333.33 x 1 with 15% tax = 49.9995 -> 50.00
        Order o = order(OrderType.TAKEAWAY, "0", "15", "0");
        o.addLine(line("333.33", 1, DiscountType.NONE, "0"));
        calc.recalculate(o);
        assertThat(o.getTaxAmount()).isEqualByComparingTo("50.00");
    }
}
