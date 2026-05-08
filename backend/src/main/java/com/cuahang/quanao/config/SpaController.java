package com.cuahang.quanao.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Controller phục vụ frontend SPA (Single Page Application).
 * Chỉ hoạt động khi app.frontend.dir được cấu hình (ví dụ khi chạy qua ngrok).
 * Tất cả route không phải /api/ hoặc /uploads/ sẽ trả về index.html
 * để React Router xử lý client-side routing.
 */
@Controller
@ConditionalOnProperty(name = "app.frontend.dir")
public class SpaController {

    @Value("${app.frontend.dir}")
    private String frontendDir;

    private String getFrontendPath() {
        return frontendDir.endsWith("/") ? frontendDir : frontendDir + "/";
    }

    // Root path
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public Resource serveRoot() {
        return new FileSystemResource(getFrontendPath() + "index.html");
    }

    // SPA client-side routes (React Router)
    // Match tất cả path KHÔNG chứa dấu chấm (không phải file tĩnh)
    // và KHÔNG bắt đầu bằng api/, uploads/, assets/, swagger/, v3/
    @GetMapping(value = "/{path:^(?!api|uploads|assets|swagger|v3|favicon)[^\\.]*$}", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public Resource forwardSpaRoutes() {
        return new FileSystemResource(getFrontendPath() + "index.html");
    }

    // SPA nested routes: /admin/products, /products/123, etc.
    @GetMapping(value = "/{path:^(?!api|uploads|assets|swagger|v3|favicon)[^\\.]*$}/**", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public Resource forwardNestedSpaRoutes() {
        return new FileSystemResource(getFrontendPath() + "index.html");
    }
}
