package lk.acpt.pos.sukiri_pos.service;

import lk.acpt.pos.sukiri_pos.dto.order.OrderResponse;
import lk.acpt.pos.sukiri_pos.dto.order.SettlePaymentRequest;

public interface PaymentService {

    /** Records payments; the order becomes PAID when they cover the grand total (spec §4.7). */
    OrderResponse addPayments(Long orderId, SettlePaymentRequest request, Long userId);
}
