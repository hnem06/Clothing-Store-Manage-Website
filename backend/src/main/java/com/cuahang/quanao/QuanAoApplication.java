package com.cuahang.quanao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling  // bật tác vụ định kỳ (tự hủy đơn chuyển khoản quá hạn)
public class QuanAoApplication {
    public static void main(String[] args) {
        SpringApplication.run(QuanAoApplication.class, args);
    }
}
