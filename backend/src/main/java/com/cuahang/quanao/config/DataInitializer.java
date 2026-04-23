package com.cuahang.quanao.config;

import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.*;
import com.cuahang.quanao.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0)
            return;
        log.info("🚀 Initializing seed data ...");

        // === USERS ===
        userRepository.save(User.builder()
                .email("admin@cuahang.com").password(passwordEncoder.encode("admin123"))
                .fullName("Quản Trị Viên").phone("0901234567").role(Role.ADMIN).isActive(true).build());

        userRepository.save(User.builder()
                .email("staff@cuahang.com").password(passwordEncoder.encode("staff123"))
                .fullName("Nhân Viên").phone("0909876543").role(Role.STAFF).isActive(true).build());

        userRepository.save(User.builder()
                .email("customer@gmail.com").password(passwordEncoder.encode("customer123"))
                .fullName("Nguyễn Văn A").phone("0912345678").role(Role.CUSTOMER).isActive(true).build());

    }
}
