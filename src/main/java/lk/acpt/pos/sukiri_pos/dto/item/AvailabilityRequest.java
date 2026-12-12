package lk.acpt.pos.sukiri_pos.dto.item;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AvailabilityRequest {
    @NotNull(message = "Available is required")
    private Boolean available;
}
