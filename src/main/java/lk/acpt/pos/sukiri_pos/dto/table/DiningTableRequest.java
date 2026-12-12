package lk.acpt.pos.sukiri_pos.dto.table;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DiningTableRequest {
    @NotBlank(message = "Table name is required")
    @Size(max = 20, message = "Table name must be at most 20 characters")
    private String name;

    private Boolean active = true;
}
