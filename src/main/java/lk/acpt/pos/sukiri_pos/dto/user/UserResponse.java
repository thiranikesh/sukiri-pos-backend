package lk.acpt.pos.sukiri_pos.dto.user;

import java.time.LocalDateTime;

import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lombok.Data;

@Data
public class UserResponse {
    private Long id;
    private String username;
    private String fullName;
    private Role role;
    private boolean active;
    private boolean mustChangePassword;
    private LocalDateTime createdAt;
}
