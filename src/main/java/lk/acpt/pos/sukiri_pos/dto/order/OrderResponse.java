package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lk.acpt.pos.sukiri_pos.entity.enums.OrderStatus;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lombok.Data;

@Data
public class OrderResponse {
    private Long id;
    private String billNo;
    private OrderType orderType;
    private OrderStatus status;
    private Long tableId;
    private String tableName;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private String deliveryAddress;

    private BigDecimal grossTotal;
    private BigDecimal discountTotal;
    private BigDecimal subtotal;
    private BigDecimal serviceChargeRate;
    private BigDecimal serviceCharge;
    private BigDecimal deliveryFee;
    private String taxName;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal grandTotal;
    private BigDecimal paidTotal;
    private BigDecimal balanceDue;

    private int kotCount;
    private boolean hasUnsentItems;
    private String createdByName;
    private String settledByName;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime voidedAt;
    private String cancelVoidReason;
    private String cancelVoidByName;

    private List<OrderLineResponse> lines;
    private List<PaymentResponse> payments;
}
