package com.cuahang.quanao.service;

import com.cuahang.quanao.config.Web2mProperties;
import com.cuahang.quanao.dto.request.ChangePasswordRequest;
import com.cuahang.quanao.dto.request.RegisterRequest;
import com.cuahang.quanao.dto.response.JwtResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.*;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.repository.OrderRepository;
import com.cuahang.quanao.repository.PasswordResetTokenRepository;
import com.cuahang.quanao.repository.UserRepository;
import com.cuahang.quanao.security.JwtTokenProvider;
import com.cuahang.quanao.service.impl.AuthServiceImpl;
import com.cuahang.quanao.service.impl.WebhookService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Kiểm thử đơn vị cho Xác thực tài khoản và Webhook thanh toán chuyển khoản. */
@ExtendWith(MockitoExtension.class)
@DisplayName("Xác thực & Thanh toán chuyển khoản")
class AuthAndWebhookServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordResetTokenRepository tokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock AuthenticationManager authenticationManager;
    @Mock OrderRepository orderRepository;

    // =====================================================================
    @Nested
    @DisplayName("Tài khoản")
    class Auth {
        AuthServiceImpl authService;
        User user;

        @BeforeEach
        void init() {
            authService = new AuthServiceImpl(userRepository, tokenRepository, passwordEncoder,
                jwtTokenProvider, authenticationManager);
            user = User.builder().id(1L).email("khach@test.com").password("HASHED_OLD")
                .fullName("Khách A").role(Role.CUSTOMER).isActive(true).build();
        }

        @AfterEach
        void clearSecurityContext() {
            SecurityContextHolder.clearContext();
        }

        @Test
        @DisplayName("TC48 – Đăng ký với email đã tồn tại → báo lỗi")
        void registerDuplicateEmail() {
            when(userRepository.existsByEmail("khach@test.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(
                new RegisterRequest("khach@test.com", "123456", "Khách A", null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("Email");
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("TC49 – Đăng ký thành công: vai trò CUSTOMER, mật khẩu được mã hóa BCrypt, trả JWT")
        void registerSuccess() {
            when(userRepository.existsByEmail("moi@test.com")).thenReturn(false);
            when(passwordEncoder.encode("123456")).thenReturn("BCRYPT_HASH");
            Authentication auth = mock(Authentication.class);
            when(authenticationManager.authenticate(any())).thenReturn(auth);
            when(jwtTokenProvider.generateToken(auth)).thenReturn("jwt-token");

            JwtResponse res = authService.register(new RegisterRequest("moi@test.com", "123456", "Người mới", "0901"));

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getRole()).isEqualTo(Role.CUSTOMER);
            assertThat(captor.getValue().getPassword()).isEqualTo("BCRYPT_HASH"); // không lưu mật khẩu gốc
            assertThat(res.accessToken()).isEqualTo("jwt-token");
        }

        @Test
        @DisplayName("TC50 – Đổi mật khẩu sai mật khẩu hiện tại → báo lỗi")
        void changePasswordWrongCurrent() {
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("khach@test.com", null, List.of()));
            when(userRepository.findByEmail("khach@test.com")).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("sai", "HASHED_OLD")).thenReturn(false);

            assertThatThrownBy(() -> authService.changePassword(new ChangePasswordRequest("sai", "matkhaumoi")))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("không đúng");
        }

        @Test
        @DisplayName("TC51 – Quên mật khẩu: tạo token đặt lại có hạn 1 giờ")
        void forgotPasswordCreatesToken() {
            when(userRepository.findByEmail("khach@test.com")).thenReturn(Optional.of(user));

            String token = authService.forgotPassword("khach@test.com");

            ArgumentCaptor<PasswordResetToken> captor = ArgumentCaptor.forClass(PasswordResetToken.class);
            verify(tokenRepository).save(captor.capture());
            assertThat(captor.getValue().getToken()).isEqualTo(token);
            assertThat(captor.getValue().getExpiryDate())
                .isBetween(LocalDateTime.now().plusMinutes(59), LocalDateTime.now().plusMinutes(61));
        }

        @Test
        @DisplayName("TC52 – Đặt lại mật khẩu với token hết hạn → báo lỗi")
        void resetWithExpiredToken() {
            PasswordResetToken expired = PasswordResetToken.builder().token("t1").user(user)
                .expiryDate(LocalDateTime.now().minusMinutes(1)).used(false).build();
            when(tokenRepository.findByToken("t1")).thenReturn(Optional.of(expired));

            assertThatThrownBy(() -> authService.resetPassword("t1", "matkhaumoi"))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("hết hạn");
        }

        @Test
        @DisplayName("TC53 – Token đặt lại chỉ dùng được 1 lần")
        void resetTokenSingleUse() {
            PasswordResetToken token = PasswordResetToken.builder().token("t2").user(user)
                .expiryDate(LocalDateTime.now().plusMinutes(30)).used(false).build();
            when(tokenRepository.findByToken("t2")).thenReturn(Optional.of(token));
            when(passwordEncoder.encode("matkhaumoi")).thenReturn("HASHED_NEW");

            authService.resetPassword("t2", "matkhaumoi");
            assertThat(user.getPassword()).isEqualTo("HASHED_NEW");
            assertThat(token.getUsed()).isTrue();

            assertThatThrownBy(() -> authService.resetPassword("t2", "lanthu2"))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("đã được sử dụng");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Webhook thanh toán Web2M")
    class Webhook {
        WebhookService webhookService;
        Web2mProperties props;
        Order order;

        @BeforeEach
        void init() {
            props = new Web2mProperties();
            props.setToken("secret-token");
            webhookService = new WebhookService(orderRepository, props);

            order = Order.builder().id(1L).orderCode("DH20261214093000AB12")
                .totalAmount(new BigDecimal("430000")).status(OrderStatus.PENDING_PAYMENT).build();
            order.setPayment(Payment.builder().order(order).method(PaymentMethod.BANK_TRANSFER)
                .status(PaymentStatus.PENDING).amount(new BigDecimal("430000")).build());
            lenient().when(orderRepository.findByOrderCode("DH20261214093000AB12")).thenReturn(Optional.of(order));
        }

        private Map<String, Object> payload(String type, String description, long amount) {
            return Map.of("status", true, "data", List.of(Map.of(
                "id", 1, "type", type, "description", description,
                "amount", amount, "transactionID", "FT26348123456")));
        }

        @Test
        @DisplayName("TC54 – Xác thực token webhook")
        void tokenValidation() {
            assertThat(webhookService.validateToken("Bearer secret-token")).isTrue();
            assertThat(webhookService.validateToken("Bearer wrong")).isFalse();
            assertThat(webhookService.validateToken(null)).isFalse();

            props.setToken("");   // chưa cấu hình token → luôn từ chối
            assertThat(webhookService.validateToken("Bearer ")).isFalse();
        }

        @Test
        @DisplayName("TC55 – Nhận đủ tiền, nội dung chứa mã đơn → thanh toán COMPLETED, đơn chuyển PENDING")
        void matchingTransaction_marksPaid() {
            webhookService.processWebhookData(payload("IN", "MBVCB.123 dh20261214093000ab12 chuyen tien", 430000));

            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(order.getPayment().getTransactionId()).isEqualTo("FT26348123456");
            assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        }

        @Test
        @DisplayName("TC56 – Chuyển thiếu tiền → không xác nhận thanh toán")
        void insufficientAmount_ignored() {
            webhookService.processWebhookData(payload("IN", "DH20261214093000AB12", 400000));

            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.PENDING);
            assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        }

        @Test
        @DisplayName("TC57 – Giao dịch tiền ra (OUT) → bỏ qua")
        void outgoingTransaction_ignored() {
            webhookService.processWebhookData(payload("OUT", "DH20261214093000AB12", 430000));

            verify(orderRepository, never()).findByOrderCode(anyString());
        }
    }
    // =====================================================================
    @Nested
    @DisplayName("Webhook dịch vụ ngân hàng (header signature)")
    class BankWebhook {
        WebhookService webhookService;
        Order order;

        @BeforeEach
        void init() {
            webhookService = new WebhookService(orderRepository, new Web2mProperties());
            ReflectionTestUtils.setField(webhookService, "bankWebhookSignature", "sig-422b");

            order = Order.builder().id(2L).orderCode("DH20261216093000CD34")
                .totalAmount(new BigDecimal("290000")).status(OrderStatus.PENDING_PAYMENT).build();
            order.setPayment(Payment.builder().order(order).method(PaymentMethod.BANK_TRANSFER)
                .status(PaymentStatus.PENDING).amount(new BigDecimal("290000")).build());
            lenient().when(orderRepository.findByOrderCode("DH20261216093000CD34")).thenReturn(Optional.of(order));
        }

        private Map<String, Object> payload(String status, String transactionId, long amount) {
            return Map.of("status", status, "message", "Thành công", "transactions", List.of(Map.of(
                "transactionID", transactionId, "amount", amount,
                "description", "CK DH20261216093000CD34 chuyen tien",
                "transactionDate", "16/12/2026 09:35:00", "type", "IN")));
        }

        @Test
        @DisplayName("TC58 – Xác thực chữ ký header signature")
        void signatureValidation() {
            assertThat(webhookService.validateSignature("sig-422b")).isTrue();
            assertThat(webhookService.validateSignature("sai")).isFalse();
            assertThat(webhookService.validateSignature(null)).isFalse();

            ReflectionTestUtils.setField(webhookService, "bankWebhookSignature", "");   // chưa cấu hình → luôn từ chối
            assertThat(webhookService.validateSignature("")).isFalse();
        }

        @Test
        @DisplayName("TC59 – status success, đủ tiền, nội dung chứa mã đơn → thanh toán COMPLETED, đơn chuyển PENDING")
        void successPayload_marksPaid() {
            webhookService.processBankWebhook(payload("success", "FT25348123456789", 290000));

            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(order.getPayment().getTransactionId()).isEqualTo("FT25348123456789");
            assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        }

        @Test
        @DisplayName("TC60 – status khác success → bỏ qua cả lô giao dịch")
        void failedStatus_ignored() {
            webhookService.processBankWebhook(payload("error", "FT25348123456789", 290000));

            verify(orderRepository, never()).findByOrderCode(anyString());
            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.PENDING);
        }

        @Test
        @DisplayName("TC61 – Gửi lại cùng giao dịch lần hai → không xử lý trùng")
        void duplicateDelivery_processedOnce() {
            webhookService.processBankWebhook(payload("success", "FT1", 290000));
            LocalDateTime paidAt = order.getPayment().getPaidAt();
            webhookService.processBankWebhook(payload("success", "FT1", 290000));

            verify(orderRepository, times(1)).save(order);
            assertThat(order.getPayment().getTransactionId()).isEqualTo("FT1");
            assertThat(order.getPayment().getPaidAt()).isEqualTo(paidAt);
        }
    }
}
