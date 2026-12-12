package lk.acpt.pos.sukiri_pos.dto.order;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SettlePaymentRequest {
    @NotNull
    private List<@Valid PaymentRequest> payments = new ArrayList<>();
}
