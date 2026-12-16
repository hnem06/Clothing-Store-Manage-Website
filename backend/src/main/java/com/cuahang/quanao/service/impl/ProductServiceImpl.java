package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.ProductRequest;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.dto.response.ProductResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.Gender;
import com.cuahang.quanao.enums.InventoryType;
import com.cuahang.quanao.exception.BadRequestException;
import com.cuahang.quanao.exception.ResourceNotFoundException;
import com.cuahang.quanao.repository.*;
import com.cuahang.quanao.service.ProductService;
import com.cuahang.quanao.util.SlugUtil;
import lombok.RequiredArgsConstructor;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final ReviewRepository reviewRepository;
    private final EntityManager entityManager;
    private final InventoryLogRepository inventoryLogRepository;
    private final com.cuahang.quanao.service.AuthService authService;

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
            .orElseThrow(() -> new ResourceNotFoundException("Danh mục", request.categoryId()));

        String slug = toSlug(request.name());
        if (productRepository.existsBySlug(slug)) slug = slug + "-" + System.currentTimeMillis();

        Product product = Product.builder()
            .name(request.name()).slug(slug).description(request.description())
            .category(category).brand(request.brand()).material(request.material())
            .gender(request.gender() != null ? request.gender() : Gender.UNISEX)
            .basePrice(request.basePrice()).salePrice(request.salePrice())
            .isFeatured(request.isFeatured() != null && request.isFeatured())
            .isActive(true).viewCount(0).build();
        product = productRepository.save(product);

        if (request.variants() != null) {
            AtomicInteger idx = new AtomicInteger(1);
            for (ProductRequest.VariantRequest vr : request.variants()) {
                String sku = (vr.sku() != null && !vr.sku().isBlank())
                    ? vr.sku()
                    : generateSku(request.name(), idx.getAndIncrement());
                ProductVariant variant = ProductVariant.builder()
                    .product(product).size(vr.size()).color(vr.color()).colorCode(vr.colorCode())
                    .imageIndex(vr.imageIndex())
                    .sku(sku)
                    .priceAdjustment(vr.priceAdjustment() != null ? vr.priceAdjustment() : BigDecimal.ZERO)
                    .stockQuantity(vr.stockQuantity() != null ? vr.stockQuantity() : 0)
                    .isActive(true).build();
                variant = variantRepository.save(variant);
                if (variant.getStockQuantity() > 0) {
                    logStock(variant, InventoryType.IMPORT, variant.getStockQuantity(), "Tồn kho ban đầu khi tạo sản phẩm");
                }
            }
        }
        if (request.imageUrls() != null) {
            AtomicInteger order = new AtomicInteger(0);
            for (String url : request.imageUrls()) {
                ProductImage image = ProductImage.builder()
                    .product(product).imageUrl(url).sortOrder(order.getAndIncrement())
                    .isPrimary(order.get() == 1).build();
                imageRepository.save(image);
            }
        }

        return toResponse(productRepository.findById(product.getId()).orElseThrow());
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", id));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setBrand(request.brand());
        product.setMaterial(request.material());
        product.setGender(request.gender());
        product.setBasePrice(request.basePrice());
        product.setSalePrice(request.salePrice());
        if (request.isFeatured() != null) product.setIsFeatured(request.isFeatured());

        if (request.categoryId() != null) {
            Category cat = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Danh mục", request.categoryId()));
            product.setCategory(cat);
        }
        productRepository.save(product);

        // Biến thể: ĐỒNG BỘ theo SKU thay vì xóa hết rồi thêm lại. Biến thể đã có trong đơn hàng / giỏ hàng / lịch sử kho
        // không thể xóa (khóa ngoại) → giữ nguyên dòng cũ, chỉ cập nhật; biến thể bị bỏ thì ẩn (ngừng bán).
        if (request.variants() != null) {
            syncVariants(product, request.variants());
        }
        // Ảnh không được bảng nào khác tham chiếu → xóa và thêm lại theo đúng thứ tự mới
        if (request.imageUrls() != null) {
            imageRepository.deleteByProductIdJpql(id);
        }

        // Clear Hibernate cache to avoid stale data
        entityManager.flush();
        entityManager.clear();

        // Re-fetch clean product
        Product freshProduct = productRepository.findById(id).orElseThrow();

        // Insert new images
        if (request.imageUrls() != null) {
            AtomicInteger order = new AtomicInteger(0);
            for (String url : request.imageUrls()) {
                ProductImage image = ProductImage.builder()
                    .product(freshProduct).imageUrl(url).sortOrder(order.getAndIncrement())
                    .isPrimary(order.get() == 1).build();
                imageRepository.save(image);
            }
        }

        entityManager.flush();
        entityManager.clear();
        return toResponse(productRepository.findById(id).orElseThrow());
    }

    /**
     * Đồng bộ danh sách biến thể của sản phẩm với danh sách admin gửi lên:
     * khớp theo SKU (hoặc cùng size + màu) → cập nhật; chưa có → thêm mới; không còn trong danh sách → ẩn.
     * Mọi thay đổi tồn kho đều ghi phiếu kho để số tồn luôn truy vết được.
     */
    private void syncVariants(Product product, List<ProductRequest.VariantRequest> requests) {
        List<ProductVariant> existing = variantRepository.findByProductId(product.getId());
        java.util.Map<String, ProductVariant> bySku = new java.util.HashMap<>();
        existing.forEach(v -> bySku.put(v.getSku(), v));
        java.util.Set<Long> kept = new java.util.HashSet<>();
        java.util.Set<String> seenSku = new java.util.HashSet<>();
        AtomicInteger idx = new AtomicInteger(existing.size() + 1);

        for (ProductRequest.VariantRequest vr : requests) {
            String sku = (vr.sku() != null && !vr.sku().isBlank())
                ? vr.sku().trim() : generateSku(product.getName(), idx.getAndIncrement());
            if (!seenSku.add(sku)) {
                throw new BadRequestException("SKU " + sku + " bị trùng trong danh sách biến thể");
            }
            ProductVariant v = bySku.get(sku);
            if (v == null) {  // đổi SKU nhưng vẫn là size + màu cũ → dùng lại dòng cũ
                v = existing.stream()
                    .filter(e -> !kept.contains(e.getId()))                 // chưa được dòng khác dùng
                    .filter(e -> !bySkuRequested(requests, e.getSku()))     // SKU cũ không được yêu cầu ở dòng khác
                    .filter(e -> java.util.Objects.equals(e.getSize(), vr.size())
                              && java.util.Objects.equals(e.getColor(), vr.color()))
                    .findFirst().orElse(null);
            }
            variantRepository.findBySku(sku)
                .filter(other -> !other.getProduct().getId().equals(product.getId()))
                .ifPresent(other -> { throw new BadRequestException("SKU " + sku + " đã được dùng cho sản phẩm \"" + other.getProduct().getName() + "\""); });
            boolean isNew = v == null;
            if (isNew) v = ProductVariant.builder().product(product).stockQuantity(0).build();
            int oldStock = v.getStockQuantity() != null ? v.getStockQuantity() : 0;
            int newStock = vr.stockQuantity() != null ? vr.stockQuantity() : oldStock;
            if (newStock < 0) throw new BadRequestException("Tồn kho không được âm (SKU " + sku + ")");

            v.setSku(sku);
            v.setSize(vr.size());
            v.setColor(vr.color());
            v.setColorCode(vr.colorCode());
            v.setImageIndex(vr.imageIndex());
            v.setPriceAdjustment(vr.priceAdjustment() != null ? vr.priceAdjustment() : BigDecimal.ZERO);
            v.setStockQuantity(newStock);
            v.setIsActive(true);
            v = variantRepository.save(v);
            kept.add(v.getId());

            if (isNew && newStock > 0) {
                logStock(v, InventoryType.IMPORT, newStock, "Tồn kho ban đầu khi thêm biến thể");
            } else if (!isNew && newStock != oldStock) {
                logStock(v, InventoryType.ADJUSTMENT, newStock, "Điều chỉnh khi sửa sản phẩm: " + oldStock + " → " + newStock);
            }
        }
        for (ProductVariant e : existing) {
            if (!kept.contains(e.getId()) && !Boolean.FALSE.equals(e.getIsActive())) {
                e.setIsActive(false);  // ngừng bán, giữ lại để đơn hàng cũ vẫn tra cứu được
                variantRepository.save(e);
            }
        }
    }

    private static boolean bySkuRequested(List<ProductRequest.VariantRequest> requests, String sku) {
        return requests.stream().anyMatch(r -> r.sku() != null && sku.equals(r.sku().trim()));
    }

    private void logStock(ProductVariant variant, InventoryType type, int quantity, String note) {
        inventoryLogRepository.save(InventoryLog.builder().variant(variant).type(type).quantity(quantity)
            .note(note).createdBy(authService.getCurrentUser()).build());
    }

    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", id));
        product.setIsActive(false);
        productRepository.save(product);
    }

    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm không tìm thấy: " + slug));
        product.setViewCount(product.getViewCount() + 1);
        productRepository.save(product);
        return toResponse(product);
    }

    public ProductResponse getById(Long id) {
        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", id));
        return toResponse(product);
    }

    public PagedResponse<ProductResponse> filter(Long categoryId, Gender gender,
            BigDecimal minPrice, BigDecimal maxPrice, String keyword,
            int page, int size, String sortBy) {
        Sort sort = switch (sortBy != null ? sortBy : "newest") {
            // Giá khách thấy = giá khuyến mãi nếu có, không thì giá gốc
            case "price_asc" -> org.springframework.data.jpa.domain.JpaSort.unsafe(Sort.Direction.ASC, "COALESCE(p.salePrice, p.basePrice)");
            case "price_desc" -> org.springframework.data.jpa.domain.JpaSort.unsafe(Sort.Direction.DESC, "COALESCE(p.salePrice, p.basePrice)");
            case "name" -> Sort.by("name").ascending();
            case "popular" -> Sort.by("viewCount").descending();
            default -> Sort.by("createdAt").descending();
        };
        Pageable pageable = PageRequest.of(page, size, sort);

        // Nếu là category cha, mở rộng lọc sang cả sub-categories
        List<Long> categoryIds = null;
        if (categoryId != null) {
            categoryIds = new ArrayList<>();
            categoryIds.add(categoryId);
            List<Long> childIds = categoryRepository.findByParentIdAndIsActiveTrue(categoryId)
                    .stream().map(c -> c.getId()).toList();
            categoryIds.addAll(childIds);
        }

        Page<Product> productPage = productRepository.filterProducts(categoryIds, gender, minPrice, maxPrice, keyword, pageable);

        List<ProductResponse> content = productPage.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(content, productPage.getNumber(), productPage.getSize(),
            productPage.getTotalElements(), productPage.getTotalPages(), productPage.isLast());
    }

    public List<ProductResponse> getFeatured() {
        final int MAX_TOTAL = 8;
        final int MAX_FEATURED = 4;

        // 1) Lấy tối đa 4 sản phẩm được set nổi bật (gần nhất theo updatedAt)
        List<Product> featured = productRepository
            .findByIsFeaturedTrueAndIsActiveTrue()
            .stream()
            .sorted((a, b) -> b.getUpdatedAt().compareTo(a.getUpdatedAt()))
            .limit(MAX_FEATURED)
            .toList();

        List<ProductResponse> result = new ArrayList<>(featured.stream().map(this::toResponse).toList());
        java.util.Set<Long> usedIds = new java.util.HashSet<>(result.stream().map(ProductResponse::id).toList());

        // 2) Nếu chưa đủ 8, bổ sung sản phẩm bán chạy nhất (không trùng)
        if (result.size() < MAX_TOTAL) {
            List<Long> bestSellingIds = productRepository
                .findBestSellingProductIds(PageRequest.of(0, MAX_TOTAL + usedIds.size()));

            for (Long pid : bestSellingIds) {
                if (result.size() >= MAX_TOTAL) break;
                if (usedIds.contains(pid)) continue;
                productRepository.findById(pid).ifPresent(p -> {
                    if (p.getIsActive()) {
                        result.add(toResponse(p));
                        usedIds.add(pid);
                    }
                });
            }
        }

        // 3) Nếu vẫn chưa đủ 8, bổ sung sản phẩm mới nhất
        if (result.size() < MAX_TOTAL) {
            int remaining = MAX_TOTAL - result.size();
            List<Long> excludeIds = new ArrayList<>(usedIds);
            if (excludeIds.isEmpty()) excludeIds.add(0L);

            List<Product> newest = productRepository
                .findNewestExcluding(excludeIds, PageRequest.of(0, remaining));

            result.addAll(newest.stream().map(this::toResponse).toList());
        }

        return result;
    }

    public List<ProductResponse> getRelated(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm", productId));
        return productRepository.findRelatedProducts(product.getCategory().getId(), productId, PageRequest.of(0, 8))
            .stream().map(this::toResponse).toList();
    }

    public ProductResponse toResponse(Product product) {
        List<ProductResponse.VariantResponse> variants = product.getVariants() != null
            ? product.getVariants().stream()
                .filter(v -> !Boolean.FALSE.equals(v.getIsActive()))  // biến thể đã bỏ không hiện cho khách / admin
                .map(v -> new ProductResponse.VariantResponse(
                v.getId(), v.getSize(), v.getColor(), v.getColorCode(), v.getImageIndex(),
                v.getSku(), v.getPriceAdjustment(), v.getStockQuantity(), v.getIsActive()
            )).toList() : List.of();

        List<ProductResponse.ImageResponse> images = product.getImages() != null
            ? product.getImages().stream().map(i -> new ProductResponse.ImageResponse(
                i.getId(), i.getImageUrl(), i.getAltText(), i.getIsPrimary()
            )).toList() : List.of();

        int totalStock = variants.stream().mapToInt(v -> v.stockQuantity() != null ? v.stockQuantity() : 0).sum();
        Double avgRating = reviewRepository.getAverageRating(product.getId());

        return new ProductResponse(
            product.getId(), product.getName(), product.getSlug(), product.getDescription(),
            product.getCategory() != null ? product.getCategory().getName() : null,
            product.getCategory() != null ? product.getCategory().getId() : null,
            product.getBrand(), product.getMaterial(),
            product.getGender() != null ? product.getGender().name() : null,
            product.getBasePrice(), product.getSalePrice(),
            variants, images, avgRating,
            (int) reviewRepository.countByProductIdAndIsApprovedTrue(product.getId()),
            totalStock, product.getIsFeatured()
        );
    }

    private String toSlug(String name) {
        return SlugUtil.toSlug(name, "san-pham");
    }

    // Generate SKU: 4 initials of product name + day + month + year(2 digits) + "-" + index
    private String generateSku(String productName, int index) {
        String[] words = productName.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (int i = 0; i < Math.min(4, words.length); i++) {
            String word = Normalizer.normalize(words[i], Normalizer.Form.NFD)
                .replaceAll("[\\u0300-\\u036f]", "")
                .replace("đ", "d").replace("Đ", "D");
            if (!word.isEmpty()) initials.append(Character.toUpperCase(word.charAt(0)));
        }
        LocalDate now = LocalDate.now();
        String datePart = "" + now.getDayOfMonth() + now.getMonthValue() + String.valueOf(now.getYear()).substring(2);
        return String.format("%s%s-%02d", initials, datePart, index);
    }
}
