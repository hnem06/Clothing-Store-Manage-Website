package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.PromotionRequest;
import com.cuahang.quanao.dto.response.PromotionResponse;
import com.cuahang.quanao.dto.response.PromotionValidationResponse;
import com.cuahang.quanao.entity.Promotion;
import com.cuahang.quanao.enums.DiscountType;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.repository.ProductRepository;
import com.cuahang.quanao.repository.PromotionRepository;
import com.cuahang.quanao.service.impl.PromotionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Kiểm thử đơn vị cho chức năng Mã khuyến mãi: tạo mã & kiểm tra mã ở trang thanh toán. */
@ExtendWith(MockitoExtension.class)
@DisplayName("PromotionService – Mã khuyến mãi")
class PromotionServiceImplTest {

    @Mock PromotionRepository promotionRepository;
    @Mock ProductRepository productRepository;
    @InjectMocks PromotionServiceImpl promotionService;

    private Promotion promo;

    @BeforeEach
    void setUp() {
        // Giảm 10%, tối đa 50.000đ, đơn tối thiểu 100.000đ, 100 lượt, đang trong thời hạn
        promo = Promotion.builder().id(1L).code("SALE10").name("Giảm 10%")
            .discountType(DiscountType.PERCENTAGE).discountValue(new BigDecimal("10"))
            .minOrderAmount(new BigDecimal("100000")).maxDiscount(new BigDecimal("50000"))
            .usageLimit(100).usedCount(0)
            .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(7))
            .isActive(true).build();
        lenient().when(promotionRepository.findByCode("SALE10")).thenReturn(Optional.of(promo));
    }

    private PromotionValidationResponse validate(String code, String subtotal) {
        return promotionService.validatePromotion(code, new BigDecimal(subtotal));
    }

    @Test
    @DisplayName("TC26 – Mã hợp lệ: tính đúng số tiền giảm (không phân biệt hoa/thường)")
    void validCode() {
        PromotionValidationResponse res = validate(" sale10 ", "300000");
        assertThat(res.valid()).isTrue();
        assertThat(res.discountAmount()).isEqualByComparingTo("30000");
    }

    @Test
    @DisplayName("TC27 – Giảm % vượt mức tối đa → chỉ giảm bằng mức tối đa")
    void cappedByMaxDiscount() {
        assertThat(validate("SALE10", "2000000").discountAmount()).isEqualByComparingTo("50000");
    }

    @Test
    @DisplayName("TC28 – Bỏ trống mã")
    void blankCode() {
        assertThat(validate("  ", "300000").valid()).isFalse();
    }

    @Test
    @DisplayName("TC29 – Mã không tồn tại")
    void unknownCode() {
        when(promotionRepository.findByCode("KHONGCO")).thenReturn(Optional.empty());
        PromotionValidationResponse res = validate("KHONGCO", "300000");
        assertThat(res.valid()).isFalse();
        assertThat(res.message()).contains("không tồn tại");
    }

    @Test
    @DisplayName("TC30 – Mã đã bị vô hiệu hóa")
    void inactiveCode() {
        promo.setIsActive(false);
        assertThat(validate("SALE10", "300000").message()).contains("vô hiệu hóa");
    }

    @Test
    @DisplayName("TC31 – Mã chưa đến ngày bắt đầu")
    void notStartedYet() {
        promo.setStartDate(LocalDateTime.now().plusDays(1));
        assertThat(validate("SALE10", "300000").message()).contains("chưa có hiệu lực");
    }

    @Test
    @DisplayName("TC32 – Mã đã hết hạn")
    void expired() {
        promo.setEndDate(LocalDateTime.now().minusMinutes(1));
        assertThat(validate("SALE10", "300000").message()).contains("hết hạn");
    }

    @Test
    @DisplayName("TC33 – Mã đã hết lượt sử dụng")
    void usageLimitReached() {
        promo.setUsedCount(100);
        assertThat(validate("SALE10", "300000").message()).contains("hết lượt");
    }

    @Test
    @DisplayName("TC34 – Đơn chưa đạt giá trị tối thiểu")
    void belowMinimumOrder() {
        PromotionValidationResponse res = validate("SALE10", "99000");
        assertThat(res.valid()).isFalse();
        assertThat(res.message()).contains("tối thiểu");
    }

    // ----------------------------- Tạo mã -----------------------------

    private PromotionRequest createRequest(String code, DiscountType type, String value,
                                           LocalDateTime start, LocalDateTime end) {
        return new PromotionRequest(code, "Khuyến mãi test", null, type, new BigDecimal(value),
            null, null, 50, start, end, true, null);
    }

    @Test
    @DisplayName("TC35 – Tạo mã thành công: mã được chuẩn hóa thành chữ in hoa")
    void createSuccess() {
        when(promotionRepository.existsByCode("TET2027")).thenReturn(false);
        when(promotionRepository.save(any(Promotion.class))).thenAnswer(inv -> inv.getArgument(0));

        PromotionResponse res = promotionService.createPromotion(createRequest("tet2027", DiscountType.FIXED_AMOUNT,
            "20000", LocalDateTime.now(), LocalDateTime.now().plusDays(10)));

        assertThat(res.code()).isEqualTo("TET2027");
        assertThat(res.usedCount()).isZero();
    }

    @Test
    @DisplayName("TC36 – Tạo mã trùng → báo lỗi")
    void createDuplicate() {
        when(promotionRepository.existsByCode("SALE10")).thenReturn(true);
        assertThatThrownBy(() -> promotionService.createPromotion(createRequest("SALE10", DiscountType.PERCENTAGE,
            "10", LocalDateTime.now(), LocalDateTime.now().plusDays(1))))
            .isInstanceOf(BadRequestException.class).hasMessageContaining("đã tồn tại");
    }

    @Test
    @DisplayName("TC37 – Ngày kết thúc trước ngày bắt đầu → báo lỗi")
    void createEndBeforeStart() {
        assertThatThrownBy(() -> promotionService.createPromotion(createRequest("NEW", DiscountType.PERCENTAGE,
            "10", LocalDateTime.now(), LocalDateTime.now().minusDays(1))))
            .isInstanceOf(BadRequestException.class);
        verify(promotionRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC38 – Giảm theo % lớn hơn 100% → báo lỗi")
    void createPercentageOver100() {
        assertThatThrownBy(() -> promotionService.createPromotion(createRequest("NEW", DiscountType.PERCENTAGE,
            "150", LocalDateTime.now(), LocalDateTime.now().plusDays(1))))
            .isInstanceOf(BadRequestException.class).hasMessageContaining("100%");
    }

    @Test
    @DisplayName("TC39 – Xóa mã = vô hiệu hóa (xóa mềm), không xóa khỏi CSDL")
    void deleteIsSoftDelete() {
        when(promotionRepository.findById(1L)).thenReturn(Optional.of(promo));

        promotionService.deletePromotion(1L);

        assertThat(promo.getIsActive()).isFalse();
        verify(promotionRepository, never()).delete(any());
    }
}
