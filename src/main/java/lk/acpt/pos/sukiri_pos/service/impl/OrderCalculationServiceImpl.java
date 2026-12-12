package lk.acpt.pos.sukiri_pos.service.impl;

import static lk.acpt.pos.sukiri_pos.util.MoneyUtil.ZERO;
import static lk.acpt.pos.sukiri_pos.util.MoneyUtil.nz;
import static lk.acpt.pos.sukiri_pos.util.MoneyUtil.percentOf;
import static lk.acpt.pos.sukiri_pos.util.MoneyUtil.scale;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.OrderLine;
import lk.acpt.pos.sukiri_pos.entity.enums.DiscountType;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.service.OrderCalculationService;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;

/**
 * <pre>
 * line_subtotal   = unit_price × quantity
 * discount_amount = PERCENT: line_subtotal × value / 100 | FIXED: value | NONE: 0   (≤ line_subtotal)
 * line_total      = line_subtotal − discount_amount
 * subtotal        = Σ line_total
 * service_charge  = DINE_IN ? subtotal × service_charge_rate / 100 : 0
 * delivery_fee    = DELIVERY ? delivery_fee : 0
 * tax_amount      = (subtotal + service_charge + delivery_fee) × tax_rate / 100
 * grand_total     = subtotal + service_charge + delivery_fee + tax_amount
 * </pre>
 * Every step is rounded to 2 decimals, HALF_UP.
 */
@Service
public class OrderCalculationServiceImpl implements OrderCalculationService {

    @Override
    public void recalculate(Order order) {
        BigDecimal subtotal = ZERO;
        BigDecimal discountTotal = ZERO;
        for (OrderLine line : order.getLines()) {
            BigDecimal lineSubtotal = scale(line.getUnitPrice().multiply(BigDecimal.valueOf(line.getQuantity())));
            BigDecimal discount = discountAmount(lineSubtotal, line.getDiscountType(), line.getDiscountValue());
            line.setLineSubtotal(lineSubtotal);
            line.setDiscountAmount(discount);
            line.setLineTotal(scale(lineSubtotal.subtract(discount)));
            subtotal = subtotal.add(line.getLineTotal());
            discountTotal = discountTotal.add(discount);
        }

        BigDecimal serviceCharge = order.getOrderType() == OrderType.DINE_IN
                ? percentOf(subtotal, order.getServiceChargeRate()) : ZERO;
        BigDecimal deliveryFee = order.getOrderType() == OrderType.DELIVERY ? scale(order.getDeliveryFee()) : ZERO;
        BigDecimal taxable = subtotal.add(serviceCharge).add(deliveryFee);
        BigDecimal tax = percentOf(taxable, order.getTaxRate());

        order.setSubtotal(scale(subtotal));
        order.setDiscountTotal(scale(discountTotal));
        order.setServiceCharge(serviceCharge);
        order.setDeliveryFee(deliveryFee);
        order.setTaxAmount(tax);
        order.setGrandTotal(scale(taxable.add(tax)));
    }

    @Override
    public BigDecimal discountAmount(BigDecimal lineSubtotal, DiscountType type, BigDecimal value) {
        if (type == null || type == DiscountType.NONE) {
            return ZERO;
        }
        BigDecimal v = nz(value);
        if (v.signum() < 0) {
            throw new BadRequestException("Discount cannot be negative");
        }
        BigDecimal amount;
        if (type == DiscountType.PERCENT) {
            if (v.compareTo(MoneyUtil.HUNDRED) > 0) {
                throw new BadRequestException("Percentage discount must be between 0 and 100");
            }
            amount = percentOf(lineSubtotal, v);
        } else {
            amount = scale(v);
        }
        if (amount.compareTo(lineSubtotal) > 0) {
            throw new BadRequestException("Discount cannot be more than the line subtotal (Rs. " + lineSubtotal + ")");
        }
        return amount;
    }
}
