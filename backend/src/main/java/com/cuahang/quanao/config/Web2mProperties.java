package com.cuahang.quanao.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "web2m")
@Getter
@Setter
public class Web2mProperties {
    private String token;
    private Bank bank = new Bank();

    @Getter
    @Setter
    public static class Bank {
        private String name;
        private String bin;
        private String accountNumber;
        private String accountName;
    }
}
