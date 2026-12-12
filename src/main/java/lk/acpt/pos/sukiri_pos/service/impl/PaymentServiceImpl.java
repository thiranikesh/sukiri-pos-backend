package lk.acpt.pos.sukiri_pos.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.order.OrderResponse;
import lk.acpt.pos.sukiri_pos.dto.order.PaymentRequest;
import lk.acpt.pos.sukiri_pos.dto.order.SettlePaymentRequest;
import lk.acpt.pos.sukiri_pos.entity.Order;
import lk.acpt.pos.sukiri_pos.entity.Payment;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.exception.BusinessRuleException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.OrderRepository;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lk.acpt.pos.sukiri_pos.service.OrderCalculationService;
import lk.acpt.pos.sukiri_pos.service.PaymentService;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lk.acpt.pos.sukiri_pos.util.TextUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final OrderCalculationService calculationService;
    private final OrderMapper orderMapper;

    @Override
    @Transactional
    public OrderResponse addPayments(Long orderId, SettlePaymentRequest request, Long userId) {
        Order order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (order.getStatus() != OrderStatus.OPEN) {
            throw new BusinessRuleException("Order is not open");
        }
        if (order.getLines().isEmpty()) {
            throw new BusinessRuleException("An order without items cannot be settled");
        }
        if (order.getOrderType() == OrderType.DELIVERY
                && (order.getCustomer() == null || TextUtil.clean(order.getDeliveryAddress()) == null)) {
            throw new BusinessRuleException("Delivery orders need a customer and a delivery address");
        }
        // Never trust stored totals blindly: recalculate before taking money.
        calculationService.recalculate(order);

        User cashier = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        BigDecimal remaining = order.getGrandTotal().subtract(OrderMapper.paidTotal(order));
        if (request.getPayments().isEmpty() && remaining.signum() > 0) {
            throw new BadRequestException("At least one payment is required");
        }

        for (PaymentRequest p : request.getPayments()) {
            BigDecimal amount = MoneyUtil.scale(p.getAmount());
            if (amount.compareTo(remaining) > 0) {
                throw new BadRequestException("Payment of Rs. " + amount + " is more than the balance due (Rs. "
                        + MoneyUtil.scale(remaining) + ")");
            }
            Payment payment = new Payment();
            payment.setMethod(p.getMethod());
            payment.setAmount(amount);
            payment.setReceivedBy(cashier);
            if (p.getMethod() == PaymentMethod.CASH) {
                BigDecimal tendered = p.getTendered() == null ? amount : MoneyUtil.scale(p.getTendered());
                if (tendered.compareTo(amount) < 0) {
                    throw new BadRequestException("Cash tendered cannot be less than the cash amount");
                }
                payment.setTendered(tendered);
                payment.setChangeGiven(MoneyUtil.scale(tendered.subtract(amount)));
            } else {
                payment.setReference(TextUtil.clean(p.getReference()));
            }
            order.addPayment(payment);
            remaining = remaining.subtract(amount);
        }

        if (remaining.signum() == 0) {
            order.setStatus(OrderStatus.PAID);
            order.setPaidAt(LocalDateTime.now());
            order.setSettledBy(cashier);
            log.info("Order {} paid: Rs. {} by {}", order.getBillNo(), order.getGrandTotal(), cashier.getUsername());
        }
        return orderMapper.toResponse(orderRepository.saveAndFlush(order));
    }
}
