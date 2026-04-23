package com.cuahang.quanao.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;
import java.util.List;

// Cho phép frontend gọi API Java mà không bị trình duyệt chặn
@Configuration
public class CorsConfig {

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}")
    private String allowedOrigins;

    // Tạo bean CorsFilter xử lí Cross-Origin Resource Sharing
    @Bean
    public CorsFilter corsFilter() {

        // Tạo obj chứa các rule CORS
        CorsConfiguration config = new CorsConfiguration();

        // Accept Cookie
        config.setAllowCredentials(true);

        // Allow Frontend URL (đọc từ biến môi trường CORS_ORIGINS)
        config.setAllowedOrigins(Arrays.asList(allowedOrigins.split(",")));

        // Accept Header
        config.setAllowedHeaders(Arrays.asList("*"));

        // Accept Method List
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // Return Cors Filter
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

        // Accept cho all end point API
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
