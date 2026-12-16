package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.ChangePasswordRequest;
import com.cuahang.quanao.dto.request.LoginRequest;
import com.cuahang.quanao.dto.request.RegisterRequest;
import com.cuahang.quanao.dto.request.UpdateProfileRequest;
import com.cuahang.quanao.dto.response.JwtResponse;
import com.cuahang.quanao.dto.response.UserResponse;
import com.cuahang.quanao.entity.PasswordResetToken;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.Role;
import com.cuahang.quanao.repository.PasswordResetTokenRepository;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.repository.UserRepository;
import com.cuahang.quanao.security.JwtTokenProvider;
import com.cuahang.quanao.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;

    public JwtResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        SecurityContextHolder.getContext().setAuthentication(auth);
        String token = tokenProvider.generateToken(auth);
        User user = userRepository.findByEmail(request.email()).orElseThrow();
        return new JwtResponse(token, toUserResponse(user));
    }

    public JwtResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email đã được sử dụng");
        }
        User user = User.builder()
            .email(request.email())
            .password(passwordEncoder.encode(request.password()))
            .fullName(request.fullName())
            .phone(request.phone())
            .role(Role.CUSTOMER)
            .isActive(true)
            .build();
        userRepository.save(user);

        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        String token = tokenProvider.generateToken(auth);
        return new JwtResponse(token, toUserResponse(user));
    }

    public User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new BadRequestException("Không tìm thấy user"));
    }

    public UserResponse getCurrentUserResponse() {
        return toUserResponse(getCurrentUser());
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(),
            user.getPhone(), user.getAvatarUrl(), user.getRole().name(), user.getIsActive(), user.getLockReason(),
            user.getBalance() != null ? user.getBalance() : java.math.BigDecimal.ZERO);
    }

    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = getCurrentUser();
        user.setFullName(request.fullName());
        user.setPhone(request.phone());
        if (request.avatarUrl() != null) {
            user.setAvatarUrl(request.avatarUrl());
        }
        userRepository.save(user);
        return toUserResponse(user);
    }

    public void changePassword(ChangePasswordRequest request) {
        User user = getCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    public String forgotPassword(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            throw new BadRequestException("Email không tồn tại trong hệ thống");
        }
        String token = java.util.UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
            .token(token)
            .user(user)
            .expiryDate(java.time.LocalDateTime.now().plusHours(1))
            .used(false)
            .build();
        passwordResetTokenRepository.save(resetToken);
        return token;
    }

    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
            .orElseThrow(() -> new BadRequestException("Token không hợp lệ"));
        if (resetToken.isExpired()) {
            throw new BadRequestException("Token đã hết hạn");
        }
        if (Boolean.TRUE.equals(resetToken.getUsed())) {
            throw new BadRequestException("Token đã được sử dụng");
        }
        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }
}
