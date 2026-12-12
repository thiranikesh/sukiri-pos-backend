package lk.acpt.pos.sukiri_pos.dto.order;

import lombok.Data;

/** Everything needed to print a customer bill: the hotel header from settings plus the order. */
@Data
public class BillResponse {
    private String hotelName;
    private String address;
    private String phone;
    private String taxRegistrationNo;
    private String billFooter;
    private OrderResponse order;
}
