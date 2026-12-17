package com.cuahang.quanao.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình thanh toán chuyển khoản (khối "payment" trong application.yml):
 * tài khoản nhận tiền in trên mã VietQR và thông tin xác thực webhook báo giao dịch ngân hàng.
 */
@Configuration
@ConfigurationProperties(prefix = "payment")
@Getter
@Setter
public class PaymentProperties {
    private Bank bank = new Bank();
    private Webhook webhook = new Webhook();

    /** Tài khoản nhận tiền (biến môi trường BANK_NAME, BANK_BIN, BANK_ACCOUNT_NUMBER, BANK_ACCOUNT_NAME). */
    @Getter
    @Setter
    public static class Bank {
        private String name;
        private String bin;
        private String accountNumber;
        private String accountName;
    }

    /** Xác thực webhook POST /api/webhook/bank. Để trống thì cách xác thực đó luôn bị từ chối. */
    @Getter
    @Setter
    public static class Webhook {
        /** Chữ ký API gửi trong header "signature" (BANK_WEBHOOK_SIGNATURE). */
        private String signature;
        /** Token gửi trong header "Authorization: Bearer ..." (BANK_WEBHOOK_TOKEN). */
        private String token;
    }
}
