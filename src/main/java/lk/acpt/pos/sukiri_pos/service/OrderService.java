package lk.acpt.pos.sukiri_pos.service;

import java.time.LocalDate;

import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.order.BillResponse;
import lk.acpt.pos.sukiri_pos.dto.order.KotResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderCreateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderLineRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderLineUpdateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderSummaryResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderUpdateRequest;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.security.UserPrincipal;

/** Order lifecycle (spec §4.6): OPEN → PAID → VOIDED, or OPEN → CANCELLED. Payments are in PaymentService. */
public interface OrderService {

    OrderResponse create(OrderCreateRequest request, Long userId);

    OrderResponse get(Long id);

    PageResponse<OrderSummaryResponse> search(LocalDate from, LocalDate to, OrderStatus status, OrderType type,
            Long userId, Long customerId, String query, int page, int size);

    OrderResponse update(Long id, OrderUpdateRequest request);

    OrderResponse addLine(Long orderId, OrderLineRequest request, Long userId);

    OrderResponse updateLine(Long orderId, Long lineId, OrderLineUpdateRequest request, Long userId);

    OrderResponse removeLine(Long orderId, Long lineId, String reason, Long userId);

    /** Marks unsent quantities as sent and returns the kitchen ticket to print. */
    KotResponse sendToKitchen(Long orderId, Long userId);

    OrderResponse cancel(Long orderId, String reason, UserPrincipal user);

    OrderResponse voidOrder(Long orderId, String reason, Long userId);

    BillResponse getBill(Long orderId);
}
