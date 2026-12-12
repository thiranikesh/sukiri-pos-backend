package lk.acpt.pos.sukiri_pos.dto.auth;

import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lombok.Data;

@Data
public class CurrentUserResponse {
    private Long id;
    private String username;
    private String fullName;
    private Role role;
    private boolean mustChangePassword;
}
