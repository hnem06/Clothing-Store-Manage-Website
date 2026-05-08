package com.cuahang.quanao.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    // Đường dẫn tới thư mục frontend build (dist/), để trống = không serve frontend
    @Value("${app.frontend.dir:}")
    private String frontendDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Map URL "/uploads/**" tới file trong thư mục "./uploads/"
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadDir + "/");

        // Serve frontend static assets (JS, CSS, images từ Vite build)
        if (frontendDir != null && !frontendDir.isEmpty()) {
            String frontendPath = frontendDir.endsWith("/") ? frontendDir : frontendDir + "/";

            registry.addResourceHandler("/assets/**")
                    .addResourceLocations("file:" + frontendPath + "assets/");

            // Serve các file ở root: favicon.svg, icons.svg, etc.
            registry.addResourceHandler("/favicon.svg", "/icons.svg", "/favicon.ico",
                            "/manifest.json", "/robots.txt")
                    .addResourceLocations("file:" + frontendPath);
        }
    }
}
