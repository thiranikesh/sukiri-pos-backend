package lk.acpt.pos.sukiri_pos.service.impl;

import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.auth.ChangePasswordRequest;
import lk.acpt.pos.sukiri_pos.dto.auth.CurrentUserResponse;
import lk.acpt.pos.sukiri_pos.dto.auth.LoginRequest;
import lk.acpt.pos.sukiri_pos.dto.auth.LoginResponse;
import lk.acpt.pos.sukiri_pos.entity.User;
import lk.acpt.pos.sukiri_pos.exception.BadRequestException;
import lk.acpt.pos.sukiri_pos.exception.ResourceNotFoundException;
import lk.acpt.pos.sukiri_pos.exception.UnauthorizedException;
import lk.acpt.pos.sukiri_pos.repository.UserRepository;
import lk.acpt.pos.sukiri_pos.security.JwtUtil;
import lk.acpt.pos.sukiri_pos.security.UserPrincipal;
import lk.acpt.pos.sukiri_pos.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ModelMapper modelMapper;

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (AuthenticationException ex) {
            // Same message for wrong password, unknown user and inactive user (spec AUTH-02/03).
            throw new UnauthorizedException("Invalid username or password");
        }
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        log.info("User '{}' logged in", principal.getUsername());
        return new LoginResponse(jwtUtil.generateToken(principal), "Bearer", jwtUtil.getExpirationMs(),
                getCurrentUser(principal.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(Long userId) {
        return modelMapper.map(findUser(userId), CurrentUserResponse.class);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = findUser(userId);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            // 400, not 401: a 401 would make the frontend log the user out.
            throw new BadRequestException("Current password is incorrect");
        }
        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new BadRequestException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        log.info("User '{}' changed their password", user.getUsername());
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
