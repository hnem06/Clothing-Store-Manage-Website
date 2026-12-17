package com.cuahang.quanao.api;

import com.cuahang.quanao.entity.Category;
import com.cuahang.quanao.entity.Product;
import com.cuahang.quanao.entity.ProductVariant;
import com.cuahang.quanao.enums.Gender;
import com.cuahang.quanao.repository.CategoryRepository;
import com.cuahang.quanao.repository.ProductRepository;
import com.cuahang.quanao.repository.ProductVariantRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử tích hợp (Integration test): khởi động toàn bộ ứng dụng Spring Boot với CSDL H2,
 * gửi request HTTP thật qua MockMvc (đi qua Spring Security + JWT filter + Controller + Service + JPA).
 * Tài khoản mẫu (admin / staff / customer) được tạo bởi DataInitializer khi CSDL trống.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("API – Kiểm thử tích hợp")
class ApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired CategoryRepository categoryRepository;
    @Autowired ProductRepository productRepository;
    @Autowired ProductVariantRepository variantRepository;

    // ----------------------------------------------------------------- helpers

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return json.readTree(body).at("/data/accessToken").asText();
    }

    private String adminToken() throws Exception { return login("admin@cuahang.com", "admin123"); }
    private String staffToken() throws Exception { return login("staff@cuahang.com", "staff123"); }
    private String customerToken() throws Exception { return login("customer@gmail.com", "customer123"); }

    /** Đăng ký 1 khách hàng mới (email ngẫu nhiên) và trả về JWT. */
    private String newCustomerToken() throws Exception {
        String email = "kh" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", "123456", "fullName", "Khách Test"))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return json.readTree(body).at("/data/accessToken").asText();
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private JsonNode data(String responseBody) throws Exception {
        return json.readTree(responseBody).get("data");
    }

    /** Tạo nhanh 1 sản phẩm (200.000đ) có 1 biến thể tồn kho 10 trực tiếp qua repository. */
    private ProductVariant seedVariant() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Category category = categoryRepository.save(Category.builder()
            .name("Áo " + suffix).slug("ao-" + suffix).sortOrder(0).isActive(true).build());
        Product product = productRepository.save(Product.builder()
            .name("Áo thun " + suffix).slug("ao-thun-" + suffix).category(category)
            .basePrice(new BigDecimal("200000")).gender(Gender.UNISEX).isActive(true).isFeatured(false).viewCount(0)
            .build());
        return variantRepository.save(ProductVariant.builder()
            .product(product).size("M").color("Đen").sku("SKU-" + suffix)
            .priceAdjustment(BigDecimal.ZERO).stockQuantity(10).isActive(true).build());
    }

    private long createAddress(String token) throws Exception {
        String body = mvc.perform(auth(post("/api/addresses"), token).content(json.writeValueAsString(Map.of(
                "receiverName", "Nguyễn Văn Test", "phone", "0912345678", "province", "Hà Nội",
                "district", "Cầu Giấy", "ward", "Dịch Vọng Hậu", "streetAddress", "144 Xuân Thủy"))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return data(body).get("id").asLong();
    }

    // ================================================================ Xác thực

    @Nested
    @DisplayName("Xác thực")
    class Authentication {

        @Test
        @DisplayName("IT01 – Đăng nhập đúng → 200 + JWT + vai trò")
        void loginSuccess() throws Exception {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@cuahang.com\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"));
        }

        @Test
        @DisplayName("IT02 – Sai mật khẩu → 401")
        void loginWrongPassword() throws Exception {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"admin@cuahang.com\",\"password\":\"sai-mat-khau\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("IT03 – Đăng ký email sai định dạng / mật khẩu < 6 ký tự → 400 kèm lỗi từng trường")
        void registerValidation() throws Exception {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"khong-phai-email\",\"password\":\"123\",\"fullName\":\"A\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.email").exists())
                .andExpect(jsonPath("$.data.password").exists());
        }

        @Test
        @DisplayName("IT04 – Gọi API cần đăng nhập mà không có token → 401")
        void noTokenReturns401() throws Exception {
            mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("IT05 – Token giả mạo → 401")
        void forgedTokenReturns401() throws Exception {
            mvc.perform(get("/api/cart").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
        }
    }

    // ================================================================ Phân quyền

    @Nested
    @DisplayName("Phân quyền theo vai trò")
    class Authorization {

        @Test
        @DisplayName("IT06 – Khách vãng lai xem được danh sách sản phẩm")
        void publicCanBrowseProducts() throws Exception {
            mvc.perform(get("/api/products")).andExpect(status().isOk());
            mvc.perform(get("/api/categories")).andExpect(status().isOk());
        }

        @Test
        @DisplayName("IT07 – CUSTOMER không xem được danh sách tất cả đơn hàng → 403")
        void customerCannotListAllOrders() throws Exception {
            mvc.perform(auth(get("/api/orders"), customerToken())).andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("IT08 – CUSTOMER không đổi được trạng thái đơn → 403")
        void customerCannotChangeOrderStatus() throws Exception {
            mvc.perform(auth(patch("/api/orders/1/status"), customerToken()).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("IT09 – CUSTOMER không thêm được sản phẩm, không xem được thống kê → 403")
        void customerCannotUseAdminApis() throws Exception {
            String token = customerToken();
            mvc.perform(auth(post("/api/products"), token).content("{}")).andExpect(status().isForbidden());
            mvc.perform(auth(get("/api/dashboard/stats"), token)).andExpect(status().isForbidden());
            mvc.perform(auth(get("/api/users"), token)).andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("IT10 – STAFF quản lý được đơn hàng nhưng không xem được thống kê/người dùng")
        void staffPermissions() throws Exception {
            String token = staffToken();
            mvc.perform(auth(get("/api/orders"), token)).andExpect(status().isOk());
            mvc.perform(auth(get("/api/inventory/low-stock"), token)).andExpect(status().isOk());
            mvc.perform(auth(get("/api/dashboard/stats"), token)).andExpect(status().isForbidden());
            mvc.perform(auth(get("/api/users"), token)).andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("IT11 – ADMIN xem được thống kê doanh thu và danh sách người dùng")
        void adminPermissions() throws Exception {
            String token = adminToken();
            mvc.perform(auth(get("/api/dashboard/stats"), token)).andExpect(status().isOk());
            mvc.perform(auth(get("/api/users"), token)).andExpect(status().isOk());
        }

        @Test
        @DisplayName("IT12 – Webhook thanh toán không có chữ ký / token hợp lệ → 401")
        void webhookRequiresToken() throws Exception {
            mvc.perform(post("/api/webhook/bank").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":true,\"data\":[]}"))
                .andExpect(status().isUnauthorized());
        }
    }

    // ================================================================ Luồng nghiệp vụ

    @Nested
    @DisplayName("Luồng mua hàng đầu-cuối")
    class PurchaseFlow {

        @Test
        @DisplayName("IT13 – Thêm giỏ → thêm địa chỉ → đặt hàng COD → trừ kho → admin xử lý đơn")
        void fullCodFlow() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();

            // 1. Thêm 2 sản phẩm vào giỏ
            mvc.perform(auth(post("/api/cart/items"), customer)
                    .content("{\"variantId\":" + variant.getId() + ",\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(2))
                .andExpect(jsonPath("$.data.totalAmount").value(400000));

            // 2. Thêm địa chỉ giao hàng
            long addressId = createAddress(customer);

            // 3. Đặt hàng từ giỏ (items = null), thanh toán COD
            String orderBody = mvc.perform(auth(post("/api/orders"), customer)
                    .content("{\"addressId\":" + addressId + ",\"paymentMethod\":\"COD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.subtotal").value(400000))
                .andExpect(jsonPath("$.data.shippingFee").value(30000))
                .andExpect(jsonPath("$.data.totalAmount").value(430000))
                .andReturn().getResponse().getContentAsString();
            long orderId = data(orderBody).get("id").asLong();

            // 4. Kho giảm 10 → 8, giỏ hàng được làm trống
            assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(8);
            mvc.perform(auth(get("/api/cart"), customer))
                .andExpect(jsonPath("$.data.totalItems").value(0));

            // 5. Khách khác không xem được đơn này
            mvc.perform(auth(get("/api/orders/" + orderId), newCustomerToken()))
                .andExpect(status().isNotFound());

            // 6. Admin xác nhận đơn; chuyển sai quy trình bị chặn
            String admin = adminToken();
            mvc.perform(auth(patch("/api/orders/" + orderId + "/status"), admin).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
            mvc.perform(auth(patch("/api/orders/" + orderId + "/status"), admin).content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isBadRequest());

            // 7. Đơn đã xác nhận → khách không tự hủy được nữa
            mvc.perform(auth(patch("/api/orders/" + orderId + "/cancel"), customer).content("{\"cancelReason\":\"đổi ý\"}"))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("IT14 – Khách hủy đơn đang chờ → kho được hoàn lại")
        void cancelRestoresStock() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();
            long addressId = createAddress(customer);

            String orderBody = mvc.perform(auth(post("/api/orders"), customer).content(
                    "{\"addressId\":" + addressId + ",\"paymentMethod\":\"COD\",\"items\":[{\"variantId\":"
                        + variant.getId() + ",\"quantity\":3}]}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            long orderId = data(orderBody).get("id").asLong();
            assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(7);

            mvc.perform(auth(patch("/api/orders/" + orderId + "/cancel"), customer).content("{\"cancelReason\":\"Đặt nhầm\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
            assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
        }

        @Test
        @DisplayName("IT15 – Chuyển khoản: webhook ngân hàng báo đủ tiền → đơn tự động được xác nhận thanh toán")
        void bankTransferWebhookFlow() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();
            long addressId = createAddress(customer);

            String orderBody = mvc.perform(auth(post("/api/orders"), customer).content(
                    "{\"addressId\":" + addressId + ",\"paymentMethod\":\"BANK_TRANSFER\",\"items\":[{\"variantId\":"
                        + variant.getId() + ",\"quantity\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andReturn().getResponse().getContentAsString();
            JsonNode order = data(orderBody);

            // Ngân hàng báo giao dịch qua webhook, nội dung chuyển khoản chứa mã đơn
            String webhook = json.writeValueAsString(Map.of("status", true, "data", java.util.List.of(Map.of(
                "id", 1, "type", "IN", "description", "CK " + order.get("orderCode").asText(),
                "amount", order.get("totalAmount").asLong(), "transactionID", "FT0001"))));
            mvc.perform(post("/api/webhook/bank").header("Authorization", "Bearer test-webhook-token")
                    .contentType(MediaType.APPLICATION_JSON).content(webhook))
                .andExpect(status().isOk());

            // Trang chờ thanh toán (polling) thấy đơn đã thanh toán
            mvc.perform(auth(get("/api/orders/" + order.get("id").asLong()), customer))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.payment.status").value("COMPLETED"));
        }

        @Test
        @DisplayName("IT16 – Số lượng âm / vượt tồn kho khi thêm giỏ → 400")
        void invalidCartQuantity() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();
            mvc.perform(auth(post("/api/cart/items"), customer)
                    .content("{\"variantId\":" + variant.getId() + ",\"quantity\":-1}"))
                .andExpect(status().isBadRequest());
            mvc.perform(auth(post("/api/cart/items"), customer)
                    .content("{\"variantId\":" + variant.getId() + ",\"quantity\":11}"))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("IT17 – Không xóa được địa chỉ của người khác")
        void cannotDeleteOthersAddress() throws Exception {
            long addressId = createAddress(newCustomerToken());
            mvc.perform(auth(delete("/api/addresses/" + addressId), newCustomerToken()))
                .andExpect(status().isNotFound());
        }
    }

    // ------------------------------------------------------------------ rà soát nghiệp vụ (viết test TRƯỚC khi sửa)

    /** Khách đặt 1 đơn (COD hoặc mã giảm giá tùy chọn) và trả về JSON của đơn. */
    private JsonNode placeOrder(String token, long variantId, int quantity, String promoCode) throws Exception {
        long addressId = createAddress(token);
        String promo = promoCode == null ? "" : ",\"promotionCode\":\"" + promoCode + "\"";
        String body = mvc.perform(auth(post("/api/orders"), token).content(
                "{\"addressId\":" + addressId + ",\"paymentMethod\":\"COD\"" + promo + ",\"items\":[{\"variantId\":"
                    + variantId + ",\"quantity\":" + quantity + "}]}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return data(body);
    }

    @Nested
    @DisplayName("Rà soát nghiệp vụ")
    class BusinessRules {

        @Test
        @DisplayName("IT18 – Sửa sản phẩm đã có người đặt: không lỗi, giữ biến thể cũ, ghi phiếu điều chỉnh kho, ẩn biến thể bị bỏ")
        void editProductThatHasOrders() throws Exception {
            ProductVariant variant = seedVariant();
            Product product = variant.getProduct();
            JsonNode order = placeOrder(newCustomerToken(), variant.getId(), 1, null);
            String admin = adminToken();

            // Admin sửa: giữ biến thể cũ (cùng SKU) nhưng đổi tồn kho 9 → 20, thêm size L
            Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "name", product.getName(), "categoryId", product.getCategory().getId(),
                "basePrice", 250000, "gender", "UNISEX", "imageUrls", java.util.List.of()));
            body.put("variants", java.util.List.of(
                Map.of("sku", variant.getSku(), "size", "M", "color", "Đen", "colorCode", "#000000", "stockQuantity", 20),
                Map.of("sku", variant.getSku() + "-L", "size", "L", "color", "Đen", "colorCode", "#000000", "stockQuantity", 5)));
            mvc.perform(auth(put("/api/products/" + product.getId()), admin).content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.variants.length()").value(2))
                .andExpect(jsonPath("$.data.totalStock").value(25));
            assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(20);

            // Thay đổi tồn kho khi sửa sản phẩm phải để lại dấu vết trong lịch sử kho
            mvc.perform(auth(get("/api/inventory/logs").param("keyword", variant.getSku()).param("type", "ADJUSTMENT"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

            // Bỏ size M khỏi sản phẩm → khách không còn thấy, nhưng đơn cũ vẫn xem được
            body.put("variants", java.util.List.of(
                Map.of("sku", variant.getSku() + "-L", "size", "L", "color", "Đen", "colorCode", "#000000", "stockQuantity", 5)));
            mvc.perform(auth(put("/api/products/" + product.getId()), admin).content(json.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.variants.length()").value(1))
                .andExpect(jsonPath("$.data.variants[0].size").value("L"));
            mvc.perform(auth(get("/api/orders/" + order.get("id").asLong()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].size").value("M"));
        }

        @Test
        @DisplayName("IT19 – Chỉ người đã nhận hàng mới đánh giá được; ADMIN xóa được đánh giá của khách, khách khác thì không")
        void adminCanDeleteCustomerReview() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();
            long productId = variant.getProduct().getId();
            long orderId = placeOrder(customer, variant.getId(), 1, null).get("id").asLong();
            String review = "{\"rating\":5,\"comment\":\"Vải đẹp\"}";

            // Chưa giao hàng → chưa được đánh giá
            mvc.perform(auth(post("/api/reviews/product/" + productId), customer).content(review))
                .andExpect(status().isBadRequest());
            String admin = adminToken();
            for (String st : new String[]{"CONFIRMED", "PROCESSING", "SHIPPING", "DELIVERED"}) {
                mvc.perform(auth(patch("/api/orders/" + orderId + "/status"), admin).content("{\"status\":\"" + st + "\"}"))
                    .andExpect(status().isOk());
            }
            String created = mvc.perform(auth(post("/api/reviews/product/" + productId), customer).content(review))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            long reviewId = data(created).get("id").asLong();

            mvc.perform(auth(delete("/api/reviews/" + reviewId), newCustomerToken()))
                .andExpect(status().isBadRequest());
            mvc.perform(auth(delete("/api/reviews/" + reviewId), admin))
                .andExpect(status().isOk());
        }

        @Test
        @DisplayName("IT20 – Khách hàng không xem được danh sách mã khuyến mãi nội bộ; ADMIN xem được")
        void customerCannotListPromotions() throws Exception {
            mvc.perform(auth(get("/api/promotions"), newCustomerToken()))
                .andExpect(status().isForbidden());
            mvc.perform(auth(get("/api/promotions"), adminToken()))
                .andExpect(status().isOk());
        }

        @Test
        @DisplayName("IT21 – Sắp xếp / lọc theo giá dùng GIÁ BÁN THỰC (giá khuyến mãi) và tìm được theo SKU")
        void sortAndFilterBySellingPrice() throws Exception {
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Category category = categoryRepository.save(Category.builder()
                .name("Giá " + suffix).slug("gia-" + suffix).sortOrder(0).isActive(true).build());
            Product discounted = productRepository.save(Product.builder()
                .name("Áo giảm giá " + suffix).slug("ao-giam-" + suffix).category(category)
                .basePrice(new BigDecimal("300000")).salePrice(new BigDecimal("100000"))
                .gender(Gender.UNISEX).isActive(true).isFeatured(false).viewCount(0).build());
            productRepository.save(Product.builder()
                .name("Áo giá thường " + suffix).slug("ao-thuong-" + suffix).category(category)
                .basePrice(new BigDecimal("200000")).gender(Gender.UNISEX).isActive(true).isFeatured(false).viewCount(0).build());
            variantRepository.save(ProductVariant.builder().product(discounted).size("M").color("Đen")
                .sku("TIM-" + suffix).priceAdjustment(BigDecimal.ZERO).stockQuantity(3).isActive(true).build());

            // Khách thấy 100.000đ < 200.000đ → áo giảm giá phải đứng đầu khi sắp giá tăng dần
            mvc.perform(get("/api/products").param("categoryId", category.getId().toString()).param("sort", "price_asc"))
                .andExpect(jsonPath("$.data.content[0].name").value("Áo giảm giá " + suffix));
            mvc.perform(get("/api/products").param("categoryId", category.getId().toString()).param("maxPrice", "150000"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
            mvc.perform(get("/api/products").param("keyword", "tim-" + suffix))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        }

        @Test
        @DisplayName("IT22 – Không xóa được danh mục còn sản phẩm; không tạo được danh mục trùng tên")
        void categoryRules() throws Exception {
            ProductVariant variant = seedVariant();
            Category category = variant.getProduct().getCategory();
            String admin = adminToken();
            mvc.perform(auth(delete("/api/categories/" + category.getId()), admin))
                .andExpect(status().isBadRequest());
            mvc.perform(multipart("/api/categories").param("name", category.getName().toUpperCase())
                    .header("Authorization", "Bearer " + admin))
                .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("IT23 – Admin tìm đơn theo mã đơn / SĐT, tìm người dùng trên toàn bộ dữ liệu")
        void adminSearchOrdersAndUsers() throws Exception {
            ProductVariant variant = seedVariant();
            String code = placeOrder(newCustomerToken(), variant.getId(), 1, null).get("orderCode").asText();
            String admin = adminToken();
            mvc.perform(auth(get("/api/orders").param("keyword", code.toLowerCase()), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].orderCode").value(code));
            mvc.perform(auth(get("/api/users").param("keyword", "customer@gmail"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        }

        @Test
        @DisplayName("IT24 – Hủy đơn có dùng mã giảm giá → hoàn lại lượt dùng mã")
        void cancelReleasesPromotionUsage() throws Exception {
            ProductVariant variant = seedVariant();
            String admin = adminToken();
            String code = "HOAN" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            String promo = mvc.perform(auth(post("/api/promotions"), admin).content(json.writeValueAsString(Map.of(
                    "code", code, "name", "Giảm 20k", "discountType", "FIXED_AMOUNT", "discountValue", 20000,
                    "minOrderAmount", 0, "usageLimit", 1, "isActive", true,
                    "startDate", java.time.LocalDateTime.now().minusDays(1).withNano(0).toString(),
                    "endDate", java.time.LocalDateTime.now().plusDays(1).withNano(0).toString()))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            long promoId = data(promo).get("id").asLong();

            String customer = newCustomerToken();
            JsonNode order = placeOrder(customer, variant.getId(), 1, code);
            assertThat(order.get("discountAmount").asLong()).isEqualTo(20000);
            mvc.perform(auth(get("/api/promotions/" + promoId), admin)).andExpect(jsonPath("$.data.usedCount").value(1));

            mvc.perform(auth(patch("/api/orders/" + order.get("id").asLong() + "/cancel"), customer)
                    .content("{\"cancelReason\":\"Đổi ý\"}"))
                .andExpect(status().isOk());
            mvc.perform(auth(get("/api/promotions/" + promoId), admin)).andExpect(jsonPath("$.data.usedCount").value(0));
        }

        @Test
        @DisplayName("IT25 – Đặt hàng với mã giảm giá không hợp lệ → báo lỗi rõ ràng, không tạo đơn, không trừ kho")
        void invalidPromotionRejectsOrder() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();
            long addressId = createAddress(customer);
            mvc.perform(auth(post("/api/orders"), customer).content(
                    "{\"addressId\":" + addressId + ",\"paymentMethod\":\"COD\",\"promotionCode\":\"KHONGCOMA\","
                        + "\"items\":[{\"variantId\":" + variant.getId() + ",\"quantity\":1}]}"))
                .andExpect(status().isBadRequest());
            assertThat(variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity()).isEqualTo(10);
        }

        @Test
        @DisplayName("IT26 – Bán hàng và hủy đơn tự ghi phiếu xuất / hoàn kho vào lịch sử kho")
        void ordersWriteInventoryLogs() throws Exception {
            ProductVariant variant = seedVariant();
            String customer = newCustomerToken();
            JsonNode order = placeOrder(customer, variant.getId(), 2, null);
            mvc.perform(auth(patch("/api/orders/" + order.get("id").asLong() + "/cancel"), customer)
                    .content("{\"cancelReason\":\"Đặt nhầm\"}"))
                .andExpect(status().isOk());
            String admin = adminToken();
            mvc.perform(auth(get("/api/inventory/logs").param("keyword", variant.getSku()).param("type", "EXPORT"), admin))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].quantity").value(2));
            mvc.perform(auth(get("/api/inventory/logs").param("keyword", variant.getSku()).param("type", "RETURN"), admin))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        }
    }
}
