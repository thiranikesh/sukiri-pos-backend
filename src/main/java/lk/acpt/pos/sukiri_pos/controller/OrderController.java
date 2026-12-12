package lk.acpt.pos.sukiri_pos.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lk.acpt.pos.sukiri_pos.dto.common.PageResponse;
import lk.acpt.pos.sukiri_pos.dto.order.BillResponse;
import lk.acpt.pos.sukiri_pos.dto.order.KotResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderCreateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderLineRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderLineUpdateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.OrderResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderSummaryResponse;
import lk.acpt.pos.sukiri_pos.dto.order.OrderUpdateRequest;
import lk.acpt.pos.sukiri_pos.dto.order.ReasonRequest;
import lk.acpt.pos.sukiri_pos.dto.order.SettlePaymentRequest;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lk.acpt.pos.sukiri_pos.security.UserPrincipal;
import lk.acpt.pos.sukiri_pos.service.OrderService;
import lk.acpt.pos.sukiri_pos.service.PaymentService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody OrderCreateRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.create(request, principal.getId());
    }

    @GetMapping
    public PageResponse<OrderSummaryResponse> search(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) OrderType type,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return orderService.search(from, to, status, type, userId, customerId, q, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id) {
        return orderService.get(id);
    }

    @PutMapping("/{id}")
    public OrderResponse update(@PathVariable Long id, @Valid @RequestBody OrderUpdateRequest request) {
        return orderService.update(id, request);
    }

    @PostMapping("/{id}/lines")
    public OrderResponse addLine(@PathVariable Long id, @Valid @RequestBody OrderLineRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.addLine(id, request, principal.getId());
    }

    @PutMapping("/{id}/lines/{lineId}")
    public OrderResponse updateLine(@PathVariable Long id, @PathVariable Long lineId,
            @Valid @RequestBody OrderLineUpdateRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.updateLine(id, lineId, request, principal.getId());
    }

    @DeleteMapping("/{id}/lines/{lineId}")
    public OrderResponse removeLine(@PathVariable Long id, @PathVariable Long lineId,
            @RequestParam(required = false) String reason, @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.removeLine(id, lineId, reason, principal.getId());
    }

    @PostMapping("/{id}/kot")
    public KotResponse sendToKitchen(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.sendToKitchen(id, principal.getId());
    }

    @PostMapping("/{id}/payments")
    public OrderResponse addPayments(@PathVariable Long id, @Valid @RequestBody SettlePaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return paymentService.addPayments(id, request, principal.getId());
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id, @Valid @RequestBody ReasonRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.cancel(id, request.getReason(), principal);
    }

    @PostMapping("/{id}/void")
    public OrderResponse voidOrder(@PathVariable Long id, @Valid @RequestBody ReasonRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return orderService.voidOrder(id, request.getReason(), principal.getId());
    }

    @GetMapping("/{id}/bill")
    public BillResponse bill(@PathVariable Long id) {
        return orderService.getBill(id);
    }
}
