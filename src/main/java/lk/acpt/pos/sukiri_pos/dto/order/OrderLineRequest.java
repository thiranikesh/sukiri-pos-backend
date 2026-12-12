package lk.acpt.pos.sukiri_pos.dto.order;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderLineRequest {
    @NotNull(message = "Item is required")
    private Long itemId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be between 1 and 999")
    @Max(value = 999, message = "Quantity must be between 1 and 999")
    private Integer quantity = 1;

    @Size(max = 150, message = "Note must be at most 150 characters")
    private String note;
}
