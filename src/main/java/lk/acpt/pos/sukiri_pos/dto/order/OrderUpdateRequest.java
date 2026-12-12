package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Changes the customer and delivery details of an OPEN order. */
@Data
public class OrderUpdateRequest {
    private Long customerId;

    @Size(max = 255)
    private String deliveryAddress;

    @PositiveOrZero(message = "Delivery fee cannot be negative")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal deliveryFee;
}
