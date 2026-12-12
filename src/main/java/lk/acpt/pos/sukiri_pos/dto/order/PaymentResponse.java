package lk.acpt.pos.sukiri_pos.dto.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lk.acpt.pos.sukiri_pos.entity.enums.PaymentMethod;
import lombok.Data;

@Data
public class PaymentResponse {
    private Long id;
    private PaymentMethod method;
    private BigDecimal amount;
    private BigDecimal tendered;
    private BigDecimal changeGiven;
    private String reference;
    private String receivedByName;
    private LocalDateTime createdAt;
}
