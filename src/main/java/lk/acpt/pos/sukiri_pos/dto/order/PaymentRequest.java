package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;
import lombok.Data;

@Data
public class PaymentRequest {
    @NotNull(message = "Payment method is required")
    private PaymentMethod method;

    /** Amount applied to the bill. */
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal amount;

    /** CASH only: the cash handed over. */
    @Digits(integer = 10, fraction = 2)
    private BigDecimal tendered;

    @Size(max = 50)
    private String reference;
}
