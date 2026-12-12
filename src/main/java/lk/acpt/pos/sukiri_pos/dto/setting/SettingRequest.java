package lk.acpt.pos.sukiri_pos.dto.setting;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SettingRequest {
    @NotBlank(message = "Hotel name is required")
    @Size(max = 100)
    private String hotelName;

    @Size(max = 255)
    private String address;

    @Size(max = 30)
    private String phone;

    @Size(max = 50)
    private String taxRegistrationNo;

    @NotBlank(message = "Tax name is required")
    @Size(max = 20)
    private String taxName;

    @NotNull(message = "Tax rate is required")
    @DecimalMin(value = "0", message = "Tax rate must be between 0 and 100")
    @DecimalMax(value = "100", message = "Tax rate must be between 0 and 100")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal taxRate;

    @NotNull(message = "Service charge is required")
    @DecimalMin(value = "0", message = "Service charge must be between 0 and 100")
    @DecimalMax(value = "100", message = "Service charge must be between 0 and 100")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal serviceChargeRate;

    @NotNull(message = "Delivery fee is required")
    @DecimalMin(value = "0", message = "Delivery fee cannot be negative")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal defaultDeliveryFee;

    @Size(max = 255)
    private String billFooter;
}
