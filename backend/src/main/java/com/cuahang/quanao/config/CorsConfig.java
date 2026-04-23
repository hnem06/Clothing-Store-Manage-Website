package com.cuahang.quanao.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

// Cho phép frontend gọi API Java mà không bị trình duyệt chặn
@Configuration
public class CorsConfig {

    // Tạo bean CorsFilter xử lí Cross-Origin Resource Sharing
    @Bean
    public CorsFilter corsFilter() {

        // Tạo obj chứa các rule CORS
        CorsConfiguration config = new CorsConfiguration();

        // Accept Cookie
        config.setAllowCredentials(true);

        // Allow Frontend URL ( 5173 React + 3000 Spring Boot + VPS IP )
        config.setAllowedOrigins(Arrays.asList("http://localhost:5173", "http://localhost:3000", "http://103.90.227.73"));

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
