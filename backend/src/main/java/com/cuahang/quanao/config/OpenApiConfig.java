package com.cuahang.quanao.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "Bearer Token";

        return new OpenAPI()
                .info(new Info()
                        .title("Clothing Store API")
                        .description("API Documentation cho Hệ Thống Quản Lý & Bán Quần Áo Online.\n\n"
                                + "## Xác thực\n"
                                + "Sử dụng JWT Bearer Token. Đăng nhập qua `/api/auth/login` để lấy token, "
                                + "sau đó nhấn **Authorize** và nhập: `Bearer <token>`\n\n"
                                + "## Phân quyền\n"
                                + "- **ADMIN**: Toàn quyền\n"
                                + "- **STAFF**: Quản lý sản phẩm, đơn hàng, kho\n"
                                + "- **CUSTOMER**: Mua sắm, giỏ hàng, đặt hàng\n\n"
                                + "## Tài khoản test\n"
                                + "| Role | Email | Password |\n"
                                + "|------|-------|----------|\n"
                                + "| Admin | admin@cuahang.com | admin123 |\n"
                                + "| Staff | staff@cuahang.com | staff123 |\n"
                                + "| Customer | customer@gmail.com | customer123 |")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Clothing Store")
                                .url("https://github.com/hnem06/Clothing-Store-Manage-Website")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Nhập JWT token lấy từ /api/auth/login")));
    }
}
