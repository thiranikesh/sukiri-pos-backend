package lk.acpt.pos.sukiri_pos.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.user.ResetPasswordRequest;
import lk.acpt.pos.sukiri_pos.dto.user.UserCreateRequest;
import lk.acpt.pos.sukiri_pos.dto.user.UserResponse;
import lk.acpt.pos.sukiri_pos.dto.user.UserUpdateRequest;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.entity.enums.Role;
import lk.acpt.pos.sukiri_pos.exception.BusinessRuleException;
import lk.acpt.pos.sukiri_pos.exception.ConflictException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lk.acpt.pos.sukiri_pos.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return userRepository.findAllByOrderByUsernameAsc().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String username = request.getUsername().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        User user = new User();
        user.setUsername(username);
        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setActive(true);
        // The admin chose this password, so the user sets their own on first login.
        user.setMustChangePassword(true);
        log.info("User '{}' created with role {}", username, request.getRole());
        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request, Long currentUserId) {
        User user = find(id);
        boolean deactivating = user.isActive() && !request.getActive();
        boolean losingAdmin = user.getRole() == Role.ADMIN && request.getRole() != Role.ADMIN;

        if (id.equals(currentUserId) && (deactivating || losingAdmin)) {
            throw new BusinessRuleException("You cannot deactivate your own account or remove your own admin role");
        }
        if (user.getRole() == Role.ADMIN && user.isActive() && (deactivating || losingAdmin)
                && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new BusinessRuleException("At least one active admin is required");
        }
        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        user.setActive(request.getActive());
        return toResponse(user);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = find(id);
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(true);
        log.info("Password reset for user '{}'", user.getUsername());
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserResponse toResponse(User user) {
        return modelMapper.map(user, UserResponse.class);
    }
}
