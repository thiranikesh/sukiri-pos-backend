package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.sukiri_pos.entity.enums.OrderType;
import lombok.Data;

@Data
public class OrderCreateRequest {
    @NotNull(message = "Order type is required")
    private OrderType orderType;

    /** Required for DINE_IN. */
    private Long tableId;

    /** Required for DELIVERY, optional otherwise. */
    private Long customerId;

    /** DELIVERY only. Defaults to the customer's saved address. */
    @Size(max = 255)
    private String deliveryAddress;

    /** DELIVERY only. Defaults to the delivery fee in settings. */
    @PositiveOrZero(message = "Delivery fee cannot be negative")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal deliveryFee;

    /** Optional first lines, so the POS can create the order with the first item tap. */
    private List<@Valid OrderLineRequest> lines = new ArrayList<>();
}
