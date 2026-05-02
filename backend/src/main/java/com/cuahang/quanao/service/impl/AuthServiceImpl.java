package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.LoginRequest;
import com.cuahang.quanao.dto.request.RegisterRequest;
import com.cuahang.quanao.dto.response.JwtResponse;
import com.cuahang.quanao.dto.response.UserResponse;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.Role;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.repository.UserRepository;
import com.cuahang.quanao.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl {

    private final UserRepository userRepository;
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
}
