package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.CartItemRequest;
import com.cuahang.quanao.dto.request.InventoryRequest;
import com.cuahang.quanao.dto.response.InventoryLogResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.InventoryType;
import com.cuahang.quanao.enums.Role;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.InsufficientStockException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.CartItemRepository;
import com.cuahang.quanao.repository.InventoryLogRepository;
import com.cuahang.quanao.repository.ProductVariantRepository;
import com.cuahang.quanao.service.impl.CartServiceImpl;
import com.cuahang.quanao.service.impl.InventoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Kiểm thử đơn vị cho Giỏ hàng và Quản lý kho. */
@ExtendWith(MockitoExtension.class)
@DisplayName("Giỏ hàng & Kho hàng")
class CartAndInventoryServiceTest {

    @Mock CartItemRepository cartItemRepository;
    @Mock ProductVariantRepository variantRepository;
    @Mock InventoryLogRepository inventoryLogRepository;
    @Mock AuthService authService;

    private User customer;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        customer = User.builder().id(1L).fullName("Khách A").role(Role.CUSTOMER).build();
        Product product = Product.builder().id(100L).name("Quần jean").slug("quan-jean")
            .basePrice(new BigDecimal("350000")).isActive(true).build();
        variant = ProductVariant.builder().id(1000L).product(product).size("30").color("Xanh").sku("QJ-30-XANH")
            .priceAdjustment(BigDecimal.ZERO).stockQuantity(10).isActive(true).build();
        lenient().when(variantRepository.findById(1000L)).thenReturn(Optional.of(variant));
    }

    // =====================================================================
    @Nested
    @DisplayName("Giỏ hàng")
    class Cart {
        CartServiceImpl cartService;

        @BeforeEach
        void init() {
            cartService = new CartServiceImpl(cartItemRepository, variantRepository);
            lenient().when(cartItemRepository.findByUserId(1L)).thenReturn(List.of());
        }

        @Test
        @DisplayName("TC40 – Thêm sản phẩm mới vào giỏ")
        void addNewItem() {
            when(cartItemRepository.findByUserIdAndVariantId(1L, 1000L)).thenReturn(Optional.empty());

            cartService.addToCart(customer, new CartItemRequest(1000L, 2));

            ArgumentCaptor<CartItem> captor = ArgumentCaptor.forClass(CartItem.class);
            verify(cartItemRepository).save(captor.capture());
            assertThat(captor.getValue().getQuantity()).isEqualTo(2);
            assertThat(captor.getValue().getUser()).isSameAs(customer);
        }

        @Test
        @DisplayName("TC41 – Thêm sản phẩm đã có trong giỏ → cộng dồn số lượng")
        void addExistingItem_accumulates() {
            CartItem existing = CartItem.builder().id(5L).user(customer).variant(variant).quantity(3).build();
            when(cartItemRepository.findByUserIdAndVariantId(1L, 1000L)).thenReturn(Optional.of(existing));

            cartService.addToCart(customer, new CartItemRequest(1000L, 4));

            assertThat(existing.getQuantity()).isEqualTo(7);
        }

        @Test
        @DisplayName("TC42 – Tổng số lượng trong giỏ vượt tồn kho → báo lỗi")
        void addBeyondStock_throws() {
            CartItem existing = CartItem.builder().id(5L).user(customer).variant(variant).quantity(8).build();
            when(cartItemRepository.findByUserIdAndVariantId(1L, 1000L)).thenReturn(Optional.of(existing));

            assertThatThrownBy(() -> cartService.addToCart(customer, new CartItemRequest(1000L, 5)))
                .isInstanceOf(InsufficientStockException.class);
            assertThat(existing.getQuantity()).isEqualTo(8);
        }

        @Test
        @DisplayName("TC43 – Sửa/xóa sản phẩm trong giỏ của người khác → không tìm thấy")
        void modifyOtherUsersCart_throws() {
            User other = User.builder().id(2L).build();
            CartItem othersItem = CartItem.builder().id(9L).user(other).variant(variant).quantity(1).build();
            when(cartItemRepository.findById(9L)).thenReturn(Optional.of(othersItem));

            assertThatThrownBy(() -> cartService.updateQuantity(customer, 9L, 5))
                .isInstanceOf(ResourceNotFoundException.class);
            assertThatThrownBy(() -> cartService.removeItem(customer, 9L))
                .isInstanceOf(ResourceNotFoundException.class);
            verify(cartItemRepository, never()).delete(any());
        }

        @Test
        @DisplayName("TC44 – Cập nhật số lượng về 0 → xóa khỏi giỏ")
        void updateToZero_deletes() {
            CartItem item = CartItem.builder().id(5L).user(customer).variant(variant).quantity(2).build();
            when(cartItemRepository.findById(5L)).thenReturn(Optional.of(item));

            cartService.updateQuantity(customer, 5L, 0);

            verify(cartItemRepository).delete(item);
        }
    }

    // =====================================================================
    @Nested
    @DisplayName("Kho hàng")
    class Inventory {
        InventoryServiceImpl inventoryService;

        @BeforeEach
        void init() {
            inventoryService = new InventoryServiceImpl(inventoryLogRepository, variantRepository, authService);
            lenient().when(authService.getCurrentUser())
                .thenReturn(User.builder().id(3L).fullName("Nhân viên kho").role(Role.STAFF).build());
            lenient().when(inventoryLogRepository.save(any(InventoryLog.class))).thenAnswer(inv -> inv.getArgument(0));
        }

        @ParameterizedTest(name = "{0} {1} sản phẩm: tồn 10 → {2}")
        @DisplayName("TC45 – Nhập / xuất / điều chỉnh / hoàn kho cập nhật tồn kho đúng")
        @CsvSource({
            "IMPORT,     5, 15",
            "EXPORT,     3,  7",
            "ADJUSTMENT, 4,  4",
            "RETURN,     2, 12"
        })
        void stockMovements(InventoryType type, int quantity, int expectedStock) {
            InventoryLogResponse res = inventoryService.createInventoryLog(
                new InventoryRequest(1000L, type, quantity, "Phiếu kho test"));

            assertThat(variant.getStockQuantity()).isEqualTo(expectedStock);
            assertThat(res.currentStock()).isEqualTo(expectedStock);
            assertThat(res.createdByName()).isEqualTo("Nhân viên kho");
        }

        @Test
        @DisplayName("TC46 – Xuất kho nhiều hơn tồn → báo lỗi, không ghi phiếu")
        void exportMoreThanStock_throws() {
            assertThatThrownBy(() -> inventoryService.createInventoryLog(
                new InventoryRequest(1000L, InventoryType.EXPORT, 11, null)))
                .isInstanceOf(BadRequestException.class);
            assertThat(variant.getStockQuantity()).isEqualTo(10);
            verify(inventoryLogRepository, never()).save(any());
        }

        @Test
        @DisplayName("TC47 – Cảnh báo sắp hết hàng: liệt kê biến thể có tồn < ngưỡng")
        void lowStockWarning() {
            variant.setStockQuantity(3);
            when(variantRepository.findLowStockActive(5)).thenReturn(List.of(variant));

            List<InventoryLogResponse> res = inventoryService.getLowStockProducts(5);

            assertThat(res).singleElement().satisfies(r -> {
                assertThat(r.variantSku()).isEqualTo("QJ-30-XANH");
                assertThat(r.currentStock()).isEqualTo(3);
            });
        }
    }
}
