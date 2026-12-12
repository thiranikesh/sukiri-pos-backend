package lk.acpt.pos.sukiri_pos.service;

import lk.acpt.pos.sukiri_pos.dto.auth.ChangePasswordRequest;
import lk.acpt.pos.sukiri_pos.dto.auth.CurrentUserResponse;
import lk.acpt.pos.sukiri_pos.dto.auth.LoginRequest;
import lk.acpt.pos.sukiri_pos.dto.auth.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    CurrentUserResponse getCurrentUser(Long userId);

    void changePassword(Long userId, ChangePasswordRequest request);
}
