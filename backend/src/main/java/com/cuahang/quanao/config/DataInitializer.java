package com.cuahang.quanao.config;

import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.*;
import com.cuahang.quanao.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return;
        log.info("🚀 Initializing seed data ...");

        // === USERS ===
        User admin = userRepository.save(User.builder()
            .email("admin@cuahang.com").password(passwordEncoder.encode("admin123"))
            .fullName("Quản Trị Viên").phone("0901234567").role(Role.ADMIN).isActive(true).build());

        User staff = userRepository.save(User.builder()
            .email("staff@cuahang.com").password(passwordEncoder.encode("staff123"))
            .fullName("Nhân Viên").phone("0909876543").role(Role.STAFF).isActive(true).build());

        User customer = userRepository.save(User.builder()
            .email("customer@gmail.com").password(passwordEncoder.encode("customer123"))
            .fullName("Nguyễn Văn A").phone("0912345678").role(Role.CUSTOMER).isActive(true).build());

        // Address for customer
        addressRepository.save(Address.builder()
            .user(customer).receiverName("Nguyễn Văn A").phone("0912345678")
            .province("TP. Hồ Chí Minh").district("Quận 1").ward("Phường Bến Nghé")
            .streetAddress("123 Lê Lợi").isDefault(true).build());

        // === CATEGORIES ===
        Category ao = categoryRepository.save(Category.builder().name("Áo").slug("ao").description("Tất cả các loại áo").isActive(true).sortOrder(1).build());
        Category quan = categoryRepository.save(Category.builder().name("Quần").slug("quan").description("Tất cả các loại quần").isActive(true).sortOrder(2).build());
        Category pkien = categoryRepository.save(Category.builder().name("Phụ kiện").slug("phu-kien").description("Phụ kiện thời trang").isActive(true).sortOrder(3).build());

        Category aoThun = categoryRepository.save(Category.builder().name("Áo thun").slug("ao-thun").description("Áo thun nam nữ").parent(ao).isActive(true).sortOrder(1).build());
        Category aoSoMi = categoryRepository.save(Category.builder().name("Áo sơ mi").slug("ao-so-mi").description("Áo sơ mi thanh lịch").parent(ao).isActive(true).sortOrder(2).build());
        Category aoKhoac = categoryRepository.save(Category.builder().name("Áo khoác").slug("ao-khoac").description("Áo khoác các loại").parent(ao).isActive(true).sortOrder(3).build());
        Category quanJean = categoryRepository.save(Category.builder().name("Quần jean").slug("quan-jean").description("Quần jean thời trang").parent(quan).isActive(true).sortOrder(1).build());
        Category quanKaki = categoryRepository.save(Category.builder().name("Quần kaki").slug("quan-kaki").description("Quần kaki công sở").parent(quan).isActive(true).sortOrder(2).build());

        // === PRODUCTS ===
        createProduct("Áo thun Basic Cotton", aoThun, Gender.UNISEX, 199000L, 149000L, true,
            "Áo thun basic chất liệu cotton 100% thoáng mát, phù hợp mặc hàng ngày.", "Cotton",
            List.of(new String[]{"M", "Trắng", "#FFFFFF"}, new String[]{"L", "Trắng", "#FFFFFF"},
                    new String[]{"M", "Đen", "#000000"}, new String[]{"L", "Đen", "#000000"},
                    new String[]{"XL", "Đen", "#000000"}),
            List.of("https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=500",
                     "https://images.unsplash.com/photo-1622445275576-721325763afe?w=500"));

        createProduct("Áo thun Oversize Street", aoThun, Gender.UNISEX, 249000L, null, true,
            "Áo thun oversize phong cách streetwear, chất cotton dày dặn.", "Cotton",
            List.of(new String[]{"L", "Xám", "#808080"}, new String[]{"XL", "Xám", "#808080"},
                    new String[]{"L", "Be", "#F5F5DC"}, new String[]{"XL", "Be", "#F5F5DC"}),
            List.of("https://images.unsplash.com/photo-1576566588028-4147f3842f27?w=500"));

        createProduct("Áo sơ mi Oxford Classic", aoSoMi, Gender.NAM, 450000L, 359000L, true,
            "Áo sơ mi Oxford cổ điển, phù hợp đi làm và dạo phố.", "Oxford Cotton",
            List.of(new String[]{"M", "Trắng", "#FFFFFF"}, new String[]{"L", "Trắng", "#FFFFFF"},
                    new String[]{"M", "Xanh nhạt", "#ADD8E6"}, new String[]{"L", "Xanh nhạt", "#ADD8E6"}),
            List.of("https://images.unsplash.com/photo-1602810318383-e386cc2a3ccf?w=500"));

        createProduct("Áo sơ mi kẻ sọc", aoSoMi, Gender.NAM, 420000L, null, false,
            "Áo sơ mi kẻ sọc hiện đại, chất liệu thoáng mát.", "Cotton Blend",
            List.of(new String[]{"M", "Xanh kẻ", "#1E90FF"}, new String[]{"L", "Xanh kẻ", "#1E90FF"}),
            List.of("https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=500"));

        createProduct("Áo khoác Bomber", aoKhoac, Gender.UNISEX, 650000L, 520000L, true,
            "Áo khoác bomber thời trang, chống gió tốt.", "Polyester",
            List.of(new String[]{"M", "Đen", "#000000"}, new String[]{"L", "Đen", "#000000"},
                    new String[]{"XL", "Đen", "#000000"}, new String[]{"M", "Xanh rêu", "#556B2F"}),
            List.of("https://images.unsplash.com/photo-1551028719-00167b16eac5?w=500"));

        createProduct("Áo khoác Hoodie", aoKhoac, Gender.UNISEX, 380000L, 299000L, true,
            "Áo hoodie ấm áp, có túi kangaroo phía trước.", "Cotton Fleece",
            List.of(new String[]{"M", "Đen", "#000000"}, new String[]{"L", "Đen", "#000000"},
                    new String[]{"M", "Xám", "#808080"}, new String[]{"L", "Xám", "#808080"}),
            List.of("https://images.unsplash.com/photo-1556821840-3a63f95609a7?w=500"));

        createProduct("Quần jean Slim Fit", quanJean, Gender.NAM, 550000L, 449000L, true,
            "Quần jean slim fit đường may tinh tế, co giãn nhẹ.", "Denim Stretch",
            List.of(new String[]{"SIZE_30", "Xanh đậm", "#191970"}, new String[]{"SIZE_31", "Xanh đậm", "#191970"},
                    new String[]{"SIZE_32", "Xanh đậm", "#191970"}, new String[]{"SIZE_30", "Đen", "#000000"}),
            List.of("https://images.unsplash.com/photo-1542272604-787c3835535d?w=500"));

        createProduct("Quần jean Rách Gối", quanJean, Gender.UNISEX, 480000L, null, false,
            "Quần jean rách gối phong cách, wash nhẹ.", "Denim",
            List.of(new String[]{"M", "Xanh wash", "#4682B4"}, new String[]{"L", "Xanh wash", "#4682B4"}),
            List.of("https://images.unsplash.com/photo-1541099649105-f69ad21f3246?w=500"));

        createProduct("Quần kaki Công sở", quanKaki, Gender.NAM, 420000L, 350000L, false,
            "Quần kaki ống đứng, phù hợp đi làm.", "Cotton Kaki",
            List.of(new String[]{"SIZE_30", "Be", "#F5F5DC"}, new String[]{"SIZE_31", "Be", "#F5F5DC"},
                    new String[]{"SIZE_32", "Be", "#F5F5DC"}, new String[]{"SIZE_30", "Đen", "#000000"}),
            List.of("https://images.unsplash.com/photo-1473966968600-fa801b869a1a?w=500"));

        createProduct("Quần kaki Jogger", quanKaki, Gender.UNISEX, 350000L, 289000L, true,
            "Quần kaki jogger bo chun ống, phong cách trẻ trung.", "Cotton Kaki",
            List.of(new String[]{"M", "Đen", "#000000"}, new String[]{"L", "Đen", "#000000"},
                    new String[]{"M", "Xám", "#808080"}, new String[]{"L", "Xám", "#808080"}),
            List.of("https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?w=500"));

        createProduct("Mũ lưỡi trai NYC", pkien, Gender.UNISEX, 180000L, null, false,
            "Mũ lưỡi trai thêu logo NYC, chất liệu cotton.", "Cotton",
            List.of(new String[]{"FREE", "Đen", "#000000"}, new String[]{"FREE", "Trắng", "#FFFFFF"}),
            List.of("https://images.unsplash.com/photo-1588850561407-ed78c334e67a?w=500"));

        createProduct("Túi tote Canvas", pkien, Gender.UNISEX, 220000L, 180000L, false,
            "Túi tote canvas siêu bền, in họa tiết minimalist.", "Canvas",
            List.of(new String[]{"FREE", "Be", "#F5F5DC"}, new String[]{"FREE", "Đen", "#000000"}),
            List.of("https://images.unsplash.com/photo-1544816155-12df9643f363?w=500"));

        log.info("✅ Seed data initialized successfully! Admin: admin@cuahang.com / admin123");
    }

    private void createProduct(String name, Category category, Gender gender,
            long basePrice, Long salePrice, boolean featured, String desc, String material,
            List<String[]> variants, List<String> images) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9\\s-]", "").replaceAll("\\s+", "-");
        Product product = productRepository.save(Product.builder()
            .name(name).slug(slug).description(desc).category(category)
            .brand("Fashion Store").material(material).gender(gender)
            .basePrice(BigDecimal.valueOf(basePrice))
            .salePrice(salePrice != null ? BigDecimal.valueOf(salePrice) : null)
            .isFeatured(featured).isActive(true).viewCount(0).build());

        int idx = 1;
        for (String[] v : variants) {
            ProductSize size;
            try { size = ProductSize.valueOf(v[0]); }
            catch (Exception e) { size = ProductSize.FREE; }

            variantRepository.save(ProductVariant.builder()
                .product(product).size(size).color(v[1]).colorCode(v[2])
                .sku(product.getId() + "-" + v[0] + "-" + (idx++))
                .priceAdjustment(BigDecimal.ZERO).stockQuantity(50)
                .isActive(true).build());
        }

        int order = 0;
        for (String url : images) {
            imageRepository.save(ProductImage.builder()
                .product(product).imageUrl(url).sortOrder(order)
                .isPrimary(order == 0).altText(name).build());
            order++;
        }
    }
}
