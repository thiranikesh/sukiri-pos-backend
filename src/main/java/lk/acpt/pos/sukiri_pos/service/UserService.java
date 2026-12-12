package lk.acpt.pos.sukiri_pos.service;

import java.util.List;

import lk.acpt.pos.sukiri_pos.dto.user.ResetPasswordRequest;
import lk.acpt.pos.sukiri_pos.dto.user.UserCreateRequest;
import lk.acpt.pos.sukiri_pos.dto.user.UserResponse;
import lk.acpt.pos.sukiri_pos.dto.user.UserUpdateRequest;

public interface UserService {

    List<UserResponse> list();

    UserResponse create(UserCreateRequest request);

    UserResponse update(Long id, UserUpdateRequest request, Long currentUserId);

    void resetPassword(Long id, ResetPasswordRequest request);
}
