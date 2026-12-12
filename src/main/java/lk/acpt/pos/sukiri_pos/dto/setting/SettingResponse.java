package lk.acpt.pos.sukiri_pos.dto.setting;

import java.math.BigDecimal;

import lombok.Data;

@Data
public class SettingResponse {
    private String hotelName;
    private String address;
    private String phone;
    private String taxRegistrationNo;
    private String taxName;
    private BigDecimal taxRate;
    private BigDecimal serviceChargeRate;
    private BigDecimal defaultDeliveryFee;
    private String billFooter;
}
