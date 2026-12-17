package com.cuahang.quanao.service;

import com.cuahang.quanao.config.PaymentProperties;
import com.cuahang.quanao.dto.request.OrderRequest;
import com.cuahang.quanao.dto.response.OrderResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.*;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.InsufficientStockException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.*;
import com.cuahang.quanao.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Kiểm thử đơn vị (Unit test) cho nghiệp vụ Đặt hàng & Quản lý đơn hàng.
 * Repository được giả lập bằng Mockito → test chạy nhanh, không cần CSDL.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService – Đặt hàng & quản lý đơn hàng")
class OrderServiceImplTest {

    @Mock OrderRepository orderRepository;
    @Mock ProductVariantRepository variantRepository;
    @Mock AddressRepository addressRepository;
    @Mock CartItemRepository cartItemRepository;
    @Mock PromotionRepository promotionRepository;
    @Mock UserRepository userRepository;
    @Mock PaymentProperties paymentProperties;
    @Mock InventoryLogRepository inventoryLogRepository;

    @InjectMocks OrderServiceImpl orderService;

    private User customer;
    private Address address;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        customer = User.builder().id(1L).email("khach@test.com").fullName("Khách A")
            .role(Role.CUSTOMER).balance(BigDecimal.ZERO).build();
        address = Address.builder().id(10L).user(customer).receiverName("Khách A").phone("0900000000")
            .province("Hà Nội").district("Cầu Giấy").ward("Dịch Vọng").streetAddress("1 Xuân Thủy").build();
        Product product = Product.builder().id(100L).name("Áo thun basic").slug("ao-thun-basic")
            .basePrice(new BigDecimal("200000")).isActive(true).build();
        variant = ProductVariant.builder().id(1000L).product(product).size("M").color("Đen").sku("AT-M-DEN")
            .priceAdjustment(BigDecimal.ZERO).stockQuantity(10).isActive(true).build();

        lenient().when(addressRepository.findById(10L)).thenReturn(Optional.of(address));
        lenient().when(variantRepository.findById(1000L)).thenReturn(Optional.of(variant));
        // Đặt hàng đọc tồn kho có khóa dòng (SELECT ... FOR UPDATE)
        lenient().when(variantRepository.findByIdForUpdate(1000L)).thenReturn(Optional.of(variant));
        lenient().when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getId() == null) o.setId(500L);
            return o;
        });
    }

    private OrderRequest request(PaymentMethod method, String promoCode, int quantity) {
        return new OrderRequest(10L, null, promoCode, method,
            List.of(new OrderRequest.OrderItemRequest(1000L, quantity)));
    }

    /** Tạo sẵn một đơn hàng (2 sản phẩm × 200.000đ + ship 30.000đ = 430.000đ) để test hủy/cập nhật. */
    private Order existingOrder(OrderStatus status, PaymentMethod method, PaymentStatus payStatus) {
        Order order = Order.builder().id(500L).orderCode("DH20260101120000ABCD").user(customer)
            .receiverName("Khách A").receiverPhone("0900000000").shippingAddress("1 Xuân Thủy, Hà Nội")
            .subtotal(new BigDecimal("400000")).shippingFee(new BigDecimal("30000"))
            .discountAmount(BigDecimal.ZERO).totalAmount(new BigDecimal("430000")).status(status).build();
        order.getItems().add(OrderItem.builder().id(1L).order(order).variant(variant)
            .productName("Áo thun basic").size("M").color("Đen").quantity(2)
            .unitPrice(new BigDecimal("200000")).totalPrice(new BigDecimal("400000")).build());
        order.setPayment(Payment.builder().id(1L).order(order).method(method).status(payStatus)
            .amount(order.getTotalAmount()).build());
        lenient().when(orderRepository.findById(500L)).thenReturn(Optional.of(order));
        return order;
    }

    // =====================================================================
    @Nested
    @DisplayName("Đặt hàng (placeOrder)")
    class PlaceOrder {

        @Test
        @DisplayName("TC01 – Đặt hàng COD hợp lệ: tính tiền đúng, trừ kho, xóa giỏ, trạng thái PENDING")
        void codOrder_success() {
            OrderResponse res = orderService.placeOrder(customer, request(PaymentMethod.COD, null, 2));

            assertThat(res.subtotal()).isEqualByComparingTo("400000");
            assertThat(res.shippingFee()).isEqualByComparingTo("30000");   // < 500k → mất phí ship
            assertThat(res.totalAmount()).isEqualByComparingTo("430000");
            assertThat(res.status()).isEqualTo("PENDING");
            assertThat(res.payment().method()).isEqualTo("COD");
            assertThat(res.payment().status()).isEqualTo("PENDING");
            assertThat(res.orderCode()).matches("DH\\d{14}[A-Z0-9]{4}");
            assertThat(variant.getStockQuantity()).isEqualTo(8);            // 10 - 2
            verify(cartItemRepository).deleteByUserId(1L);
        }

        @Test
        @DisplayName("TC02 – Đơn từ 500.000đ được miễn phí vận chuyển")
        void freeShipping_whenSubtotalAtLeast500k() {
            OrderResponse res = orderService.placeOrder(customer, request(PaymentMethod.COD, null, 3));

            assertThat(res.subtotal()).isEqualByComparingTo("600000");
            assertThat(res.shippingFee()).isEqualByComparingTo("0");
            assertThat(res.totalAmount()).isEqualByComparingTo("600000");
        }

        @Test
        @DisplayName("TC03 – Đặt vượt tồn kho → báo lỗi, không tạo đơn")
        void insufficientStock_throws() {
            assertThatThrownBy(() -> orderService.placeOrder(customer, request(PaymentMethod.COD, null, 11)))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("chỉ còn 10");
            verify(orderRepository, never()).save(any());
            assertThat(variant.getStockQuantity()).isEqualTo(10);
        }

        @Test
        @DisplayName("TC04 – Dùng địa chỉ của người khác → bị từ chối")
        void addressOfAnotherUser_throws() {
            address.setUser(User.builder().id(2L).build());

            assertThatThrownBy(() -> orderService.placeOrder(customer, request(PaymentMethod.COD, null, 1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Địa chỉ");
        }

        @Test
        @DisplayName("TC05 – Chuyển khoản: đơn khởi tạo ở trạng thái PENDING_PAYMENT")
        void bankTransfer_startsPendingPayment() {
            OrderResponse res = orderService.placeOrder(customer, request(PaymentMethod.BANK_TRANSFER, null, 1));

            assertThat(res.status()).isEqualTo("PENDING_PAYMENT");
            assertThat(res.payment().status()).isEqualTo("PENDING");
        }

        @Test
        @DisplayName("TC06 – Thanh toán bằng số dư không đủ tiền → báo lỗi")
        void balanceNotEnough_throws() {
            assertThatThrownBy(() -> orderService.placeOrder(customer, request(PaymentMethod.BALANCE, null, 1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Số dư");
        }

        @Test
        @DisplayName("TC07 – Thanh toán bằng số dư đủ tiền → trừ số dư, thanh toán COMPLETED")
        void balanceEnough_deductsBalance() {
            customer.setBalance(new BigDecimal("1000000"));

            OrderResponse res = orderService.placeOrder(customer, request(PaymentMethod.BALANCE, null, 1));

            assertThat(res.payment().status()).isEqualTo("COMPLETED");
            assertThat(customer.getBalance()).isEqualByComparingTo("770000"); // 1.000.000 - 230.000
        }

        @Test
        @DisplayName("TC08 – Mã giảm 10% có trần 30.000đ: giảm đúng trần, tăng lượt dùng (nhập chữ thường vẫn nhận)")
        void percentagePromotion_cappedByMaxDiscount() {
            Promotion promo = Promotion.builder().id(1L).code("SALE10").name("Giảm 10%")
                .discountType(DiscountType.PERCENTAGE).discountValue(new BigDecimal("10"))
                .maxDiscount(new BigDecimal("30000")).minOrderAmount(BigDecimal.ZERO).usedCount(0)
                .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(1))
                .isActive(true).build();
            when(promotionRepository.findByCodeForUpdate("SALE10")).thenReturn(Optional.of(promo));

            OrderResponse res = orderService.placeOrder(customer, request(PaymentMethod.COD, "sale10", 2));

            assertThat(res.discountAmount()).isEqualByComparingTo("30000");   // 10% của 400k = 40k → trần 30k
            assertThat(res.totalAmount()).isEqualByComparingTo("400000");     // 400k + 30k ship - 30k
            assertThat(promo.getUsedCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("TC09 – Mã giảm cố định lớn hơn giá trị đơn → tổng tiền không bị âm")
        void fixedPromotion_neverMakesTotalNegative() {
            Promotion promo = Promotion.builder().id(2L).code("BIG").name("Giảm 1 triệu")
                .discountType(DiscountType.FIXED_AMOUNT).discountValue(new BigDecimal("1000000"))
                .minOrderAmount(BigDecimal.ZERO).usedCount(0)
                .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(1))
                .isActive(true).build();
            when(promotionRepository.findByCodeForUpdate("BIG")).thenReturn(Optional.of(promo));

            OrderResponse res = orderService.placeOrder(customer, request(PaymentMethod.COD, "BIG", 1));

            assertThat(res.discountAmount()).isEqualByComparingTo("200000");  // tối đa bằng tạm tính
            assertThat(res.totalAmount()).isEqualByComparingTo("30000");      // chỉ còn phí ship
        }

        @Test
        @DisplayName("TC10 – Mã đã hết hạn → báo lỗi rõ ràng, không tạo đơn, không trừ kho, không tăng lượt dùng")
        void expiredPromotion_rejected() {
            Promotion promo = Promotion.builder().id(3L).code("OLD").name("Hết hạn")
                .discountType(DiscountType.FIXED_AMOUNT).discountValue(new BigDecimal("50000"))
                .minOrderAmount(BigDecimal.ZERO).usedCount(0)
                .startDate(LocalDateTime.now().minusDays(10)).endDate(LocalDateTime.now().minusDays(1))
                .isActive(true).build();
            when(promotionRepository.findByCodeForUpdate("OLD")).thenReturn(Optional.of(promo));

            // Trước đây mã hỏng bị bỏ qua âm thầm → khách tưởng được giảm nhưng phải trả đủ tiền
            assertThatThrownBy(() -> orderService.placeOrder(customer, request(PaymentMethod.COD, "OLD", 1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("hết hạn");
            assertThat(promo.getUsedCount()).isZero();
            verify(orderRepository, never()).save(any(Order.class));
        }

        @Test
        @DisplayName("TC11 – Đặt hàng từ giỏ hàng trống → báo lỗi")
        void emptyCart_throws() {
            when(cartItemRepository.findByUserId(1L)).thenReturn(List.of());
            OrderRequest fromCart = new OrderRequest(10L, null, null, PaymentMethod.COD, null);

            assertThatThrownBy(() -> orderService.placeOrder(customer, fromCart))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Giỏ hàng trống");
        }

        @Test
        @DisplayName("TC12 – Số lượng ≤ 0 → báo lỗi (chặn tăng kho trái phép)")
        void nonPositiveQuantity_throws() {
            assertThatThrownBy(() -> orderService.placeOrder(customer, request(PaymentMethod.COD, null, -5)))
                .isInstanceOf(BadRequestException.class);
            assertThat(variant.getStockQuantity()).isEqualTo(10);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Khách hủy đơn (cancelOrder)")
    class CancelOrder {

        @Test
        @DisplayName("TC13 – Hủy đơn của người khác → bị từ chối")
        void cancelOtherUsersOrder_throws() {
            existingOrder(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.PENDING);
            User other = User.builder().id(99L).build();

            assertThatThrownBy(() -> orderService.cancelOrder(500L, other, "đổi ý"))
                .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("TC14 – Đơn đang giao thì không được hủy")
        void cancelShippingOrder_throws() {
            existingOrder(OrderStatus.SHIPPING, PaymentMethod.COD, PaymentStatus.PENDING);

            assertThatThrownBy(() -> orderService.cancelOrder(500L, customer, "đổi ý"))
                .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("TC15 – Hủy đơn COD đang chờ: trả lại kho, thanh toán FAILED")
        void cancelPendingCod_restoresStock() {
            Order order = existingOrder(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.PENDING);

            OrderResponse res = orderService.cancelOrder(500L, customer, "Đặt nhầm size");

            assertThat(res.status()).isEqualTo("CANCELLED");
            assertThat(res.cancelReason()).isEqualTo("Đặt nhầm size");
            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.FAILED);
            assertThat(variant.getStockQuantity()).isEqualTo(12);   // 10 + 2
        }

        @Test
        @DisplayName("TC16 – Hủy đơn đã chuyển khoản: hoàn tiền vào số dư tài khoản")
        void cancelPaidOrder_refundsToBalance() {
            Order order = existingOrder(OrderStatus.PENDING, PaymentMethod.BANK_TRANSFER, PaymentStatus.COMPLETED);

            OrderResponse res = orderService.cancelOrder(500L, customer, null);

            assertThat(res.refundAmount()).isEqualByComparingTo("430000");
            assertThat(customer.getBalance()).isEqualByComparingTo("430000");
            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Admin cập nhật trạng thái (updateStatus)")
    class UpdateStatus {

        @ParameterizedTest(name = "{0} → {1} : hợp lệ = {2}")
        @DisplayName("TC17 – Máy trạng thái đơn hàng")
        @CsvSource({
            "PENDING_PAYMENT, PENDING,    true",
            "PENDING,         CONFIRMED,  true",
            "CONFIRMED,       PROCESSING, true",
            "PROCESSING,      SHIPPING,   true",
            "SHIPPING,        DELIVERED,  true",
            "PENDING,         CANCELLED,  true",
            "DELIVERED,       RETURNED,   true",
            "DELIVERED,       PENDING,    false",
            "CANCELLED,       SHIPPING,   false",
            "PENDING,         DELIVERED,  false",
            "SHIPPING,        CANCELLED,  false",
            "RETURNED,        PENDING,    false"
        })
        void transitionRules(OrderStatus from, OrderStatus to, boolean expected) {
            assertThat(OrderServiceImpl.canTransition(from, to)).isEqualTo(expected);
        }

        @Test
        @DisplayName("TC18 – Chuyển trạng thái sai quy trình (DELIVERED → PENDING) → báo lỗi")
        void invalidTransition_throws() {
            Order order = existingOrder(OrderStatus.DELIVERED, PaymentMethod.COD, PaymentStatus.COMPLETED);

            assertThatThrownBy(() -> orderService.updateStatus(500L, OrderStatus.PENDING))
                .isInstanceOf(BadRequestException.class);
            assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
        }

        @Test
        @DisplayName("TC19 – Admin hủy đơn COD: vẫn trả lại tồn kho")
        void adminCancelCod_restoresStock() {
            existingOrder(OrderStatus.CONFIRMED, PaymentMethod.COD, PaymentStatus.PENDING);

            orderService.updateStatus(500L, OrderStatus.CANCELLED);

            assertThat(variant.getStockQuantity()).isEqualTo(12);
        }

        @Test
        @DisplayName("TC20 – Giao thành công đơn COD → thanh toán COMPLETED")
        void delivered_marksCodPaid() {
            Order order = existingOrder(OrderStatus.SHIPPING, PaymentMethod.COD, PaymentStatus.PENDING);

            orderService.updateStatus(500L, OrderStatus.DELIVERED);

            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
            assertThat(order.getPayment().getPaidAt()).isNotNull();
        }

        @Test
        @DisplayName("TC21 – Trả hàng sau khi giao: hoàn tiền + trả kho")
        void returned_refundsAndRestocks() {
            existingOrder(OrderStatus.DELIVERED, PaymentMethod.COD, PaymentStatus.COMPLETED);

            OrderResponse res = orderService.updateStatus(500L, OrderStatus.RETURNED);

            assertThat(res.status()).isEqualTo("RETURNED");
            assertThat(customer.getBalance()).isEqualByComparingTo("430000");
            assertThat(variant.getStockQuantity()).isEqualTo(12);
        }

        @Test
        @DisplayName("TC22 – Admin xác nhận đã nhận chuyển khoản (PENDING_PAYMENT → PENDING)")
        void confirmBankTransferManually() {
            Order order = existingOrder(OrderStatus.PENDING_PAYMENT, PaymentMethod.BANK_TRANSFER, PaymentStatus.PENDING);

            orderService.updateStatus(500L, OrderStatus.PENDING);

            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Phân quyền xem đơn & đổi phương thức thanh toán")
    class AccessAndPayment {

        @Test
        @DisplayName("TC23 – Khách xem đơn của người khác → 404 (không lộ thông tin)")
        void otherCustomerCannotViewOrder() {
            existingOrder(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.PENDING);
            User other = User.builder().id(2L).role(Role.CUSTOMER).build();

            assertThatThrownBy(() -> orderService.getOrderForUser(500L, other))
                .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("TC24 – Nhân viên xem được mọi đơn")
        void staffCanViewAnyOrder() {
            existingOrder(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.PENDING);
            User staff = User.builder().id(3L).role(Role.STAFF).build();

            assertThat(orderService.getOrderForUser(500L, staff).id()).isEqualTo(500L);
        }

        @Test
        @DisplayName("TC25 – Đơn đã thanh toán thì không cho đổi phương thức (tránh mất tiền)")
        void cannotChangeMethodAfterPaid() {
            existingOrder(OrderStatus.PENDING, PaymentMethod.BALANCE, PaymentStatus.COMPLETED);

            assertThatThrownBy(() -> orderService.changePaymentMethod(500L, customer, PaymentMethod.COD))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("đã được thanh toán");
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Rà soát nghiệp vụ – kho, mã giảm giá, đơn quá hạn")
    class BusinessReview {

        private Promotion promo(String code, int used) {
            return Promotion.builder().id(9L).code(code).name("Giảm 20k")
                .discountType(DiscountType.FIXED_AMOUNT).discountValue(new BigDecimal("20000"))
                .minOrderAmount(BigDecimal.ZERO).usedCount(used).usageLimit(10)
                .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(1))
                .isActive(true).build();
        }

        @Test
        @DisplayName("TC62 – Mã không tồn tại → báo lỗi, không tạo đơn")
        void unknownPromotion_rejected() {
            when(promotionRepository.findByCodeForUpdate("KHONGCO")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.placeOrder(customer, request(PaymentMethod.COD, "khongco", 1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không tồn tại");
            verify(orderRepository, never()).save(any(Order.class));
        }

        @Test
        @DisplayName("TC63 – Đặt hàng ghi phiếu XUẤT kho; đơn lưu lại mã đã dùng")
        void placeOrder_writesExportLog_andRemembersCode() {
            when(promotionRepository.findByCodeForUpdate("GIAM20")).thenReturn(Optional.of(promo("GIAM20", 0)));

            orderService.placeOrder(customer, request(PaymentMethod.COD, "GIAM20", 2));

            verify(inventoryLogRepository).save(argThat(log -> log.getType() == InventoryType.EXPORT
                && log.getQuantity() == 2 && log.getVariant() == variant && log.getCreatedBy() == customer));
            verify(orderRepository, atLeastOnce()).save(argThat(o -> "GIAM20".equals(o.getPromotionCode())));
        }

        @Test
        @DisplayName("TC64 – Khách hủy đơn có mã → trả lại lượt dùng mã và ghi phiếu HOÀN kho")
        void cancel_releasesPromotion_andWritesReturnLog() {
            Order order = existingOrder(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.PENDING);
            order.setPromotionCode("GIAM20");
            Promotion promo = promo("GIAM20", 3);
            when(promotionRepository.findByCodeForUpdate("GIAM20")).thenReturn(Optional.of(promo));

            orderService.cancelOrder(500L, customer, "Đổi ý");

            assertThat(promo.getUsedCount()).isEqualTo(2);
            assertThat(variant.getStockQuantity()).isEqualTo(12);
            verify(inventoryLogRepository).save(argThat(log -> log.getType() == InventoryType.RETURN && log.getQuantity() == 2));
        }

        @Test
        @DisplayName("TC65 – Lượt dùng mã không bao giờ âm khi hoàn trả")
        void releasePromotion_neverNegative() {
            Order order = existingOrder(OrderStatus.PENDING, PaymentMethod.COD, PaymentStatus.PENDING);
            order.setPromotionCode("GIAM20");
            Promotion promo = promo("GIAM20", 0);
            when(promotionRepository.findByCodeForUpdate("GIAM20")).thenReturn(Optional.of(promo));

            orderService.cancelOrder(500L, customer, "Đổi ý");

            assertThat(promo.getUsedCount()).isZero();
        }

        @Test
        @DisplayName("TC66 – Đơn chuyển khoản quá hạn chưa trả tiền → tự hủy, trả kho, thanh toán FAILED")
        void autoCancel_expiredUnpaidOrders() {
            Order order = existingOrder(OrderStatus.PENDING_PAYMENT, PaymentMethod.BANK_TRANSFER, PaymentStatus.PENDING);
            LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
            when(orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, cutoff)).thenReturn(List.of(order));

            int cancelled = orderService.cancelUnpaidOrdersCreatedBefore(cutoff);

            assertThat(cancelled).isEqualTo(1);
            assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.getCancelReason()).contains("quá hạn");
            assertThat(order.getPayment().getStatus()).isEqualTo(PaymentStatus.FAILED);
            assertThat(variant.getStockQuantity()).isEqualTo(12);
        }

        @Test
        @DisplayName("TC67 – Ảnh dòng đơn là ảnh của đúng màu đã chọn (imageIndex), sai chỉ số thì lấy ảnh đầu")
        void itemImage_followsChosenColour() {
            Product p = variant.getProduct();
            p.setImages(new java.util.ArrayList<>(List.of(
                ProductImage.builder().imageUrl("/den.jpg").sortOrder(0).build(),
                ProductImage.builder().imageUrl("/trang.jpg").sortOrder(1).build())));
            variant.setImageIndex(1);
            assertThat(OrderServiceImpl.variantImageUrl(variant)).isEqualTo("/trang.jpg");
            variant.setImageIndex(7);
            assertThat(OrderServiceImpl.variantImageUrl(variant)).isEqualTo("/den.jpg");
        }
    }
}
