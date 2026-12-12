package lk.acpt.pos.sukiri_pos.dto.customer;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class CustomerResponse {
    private Long id;
    private String name;
    private String phone;
    private String address;
    private String notes;
    private LocalDateTime createdAt;
}
