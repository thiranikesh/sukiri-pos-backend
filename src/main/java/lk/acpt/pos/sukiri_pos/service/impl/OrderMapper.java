package lk.acpt.pos.sukiri_pos.service.impl;

import static lk.acpt.pos.sukiri_pos.util.MoneyUtil.ZERO;
import static lk.acpt.pos.sukiri_pos.util.MoneyUtil.scale;

import java.math.BigDecimal;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import lk.acpt.pos.sukiri_pos.dto.order.OrderLineResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderSummaryResponse;
import lk.acpt.pos.sukiri_pos.dto.order.PaymentResponse;
import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.OrderLine;
import lk.acpt.pos.sukiri_pos.entity.Payment;
import lk.acpt.pos.sukiri_pos.entity.User;

/**
 * Order entity → DTO. ModelMapper copies the flat fields; names of related entities and
 * computed values (paid total, balance due) are set explicitly. Used only by service impls.
 */
@Component
class OrderMapper {

    private final ModelMapper modelMapper;

    OrderMapper(ModelMapper modelMapper) {
        this.modelMapper = modelMapper;
        // Lines and payments are mapped by hand below; skip ModelMapper's deep copy of the collections.
        modelMapper.typeMap(Order.class, OrderResponse.class).addMappings(m -> {
            m.skip(OrderResponse::setLines);
            m.skip(OrderResponse::setPayments);
        });
    }

    OrderResponse toResponse(Order order) {
        OrderResponse res = new OrderResponse();
        modelMapper.map(order, res);
        if (order.getTable() != null) {
            res.setTableId(order.getTable().getId());
            res.setTableName(order.getTable().getName());
        }
        if (order.getCustomer() != null) {
            res.setCustomerId(order.getCustomer().getId());
            res.setCustomerName(order.getCustomer().getName());
            res.setCustomerPhone(order.getCustomer().getPhone());
        }
        res.setCreatedByName(name(order.getCreatedBy()));
        res.setSettledByName(name(order.getSettledBy()));
        res.setCancelVoidByName(name(order.getCancelVoidBy()));

        res.setLines(order.getLines().stream().map(this::toLine).toList());
        res.setPayments(order.getPayments().stream().map(this::toPayment).toList());

        BigDecimal gross = order.getLines().stream().map(OrderLine::getLineSubtotal).reduce(ZERO, BigDecimal::add);
        BigDecimal paid = paidTotal(order);
        res.setGrossTotal(scale(gross));
        res.setPaidTotal(paid);
        res.setBalanceDue(scale(order.getGrandTotal().subtract(paid).max(BigDecimal.ZERO)));
        res.setHasUnsentItems(order.getLines().stream().anyMatch(l -> l.getUnsentQty() > 0));
        return res;
    }

    OrderSummaryResponse toSummary(Order order) {
        OrderSummaryResponse res = new OrderSummaryResponse();
        res.setId(order.getId());
        res.setBillNo(order.getBillNo());
        res.setOrderType(order.getOrderType());
        res.setStatus(order.getStatus());
        res.setTableName(order.getTable() == null ? null : order.getTable().getName());
        res.setCustomerName(order.getCustomer() == null ? null : order.getCustomer().getName());
        res.setCustomerPhone(order.getCustomer() == null ? null : order.getCustomer().getPhone());
        res.setGrandTotal(order.getGrandTotal());
        res.setCreatedByName(name(order.getCreatedBy()));
        res.setCreatedAt(order.getCreatedAt());
        res.setPaidAt(order.getPaidAt());
        return res;
    }

    static BigDecimal paidTotal(Order order) {
        return scale(order.getPayments().stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private OrderLineResponse toLine(OrderLine line) {
        OrderLineResponse res = new OrderLineResponse();
        res.setId(line.getId());
        res.setItemId(line.getItem().getId());
        res.setItemName(line.getItemName());
        res.setUnitPrice(line.getUnitPrice());
        res.setQuantity(line.getQuantity());
        res.setLineSubtotal(line.getLineSubtotal());
        res.setDiscountType(line.getDiscountType());
        res.setDiscountValue(line.getDiscountValue());
        res.setDiscountAmount(line.getDiscountAmount());
        res.setDiscountReason(line.getDiscountReason());
        res.setDiscountByName(name(line.getDiscountBy()));
        res.setLineTotal(line.getLineTotal());
        res.setNote(line.getNote());
        res.setKotSentQty(line.getKotSentQty());
        res.setUnsentQty(line.getUnsentQty());
        return res;
    }

    private PaymentResponse toPayment(Payment payment) {
        PaymentResponse res = modelMapper.map(payment, PaymentResponse.class);
        res.setReceivedByName(name(payment.getReceivedBy()));
        return res;
    }

    private static String name(User user) {
        return user == null ? null : user.getFullName();
    }
}
