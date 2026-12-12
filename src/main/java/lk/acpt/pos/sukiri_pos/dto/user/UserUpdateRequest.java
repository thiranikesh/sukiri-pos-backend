package lk.acpt.pos.sukiri_pos.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lombok.Data;

@Data
public class UserUpdateRequest {
    @NotBlank(message = "Full name is required")
    @Size(max = 100)
    private String fullName;

    @NotNull(message = "Role is required")
    private Role role;

    @NotNull(message = "Active is required")
    private Boolean active;
}
