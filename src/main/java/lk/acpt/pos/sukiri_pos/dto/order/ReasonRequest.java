package lk.acpt.pos.sukiri_pos.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ReasonRequest {
    @NotBlank(message = "Reason is required")
    @Size(min = 3, max = 255, message = "Reason must be 3-255 characters")
    private String reason;
}
