package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.config.PaymentProperties;
import com.cuahang.quanao.dto.request.OrderRequest;
import com.cuahang.quanao.dto.response.OrderResponse;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.*;
import com.cuahang.quanao.exception.*;
import com.cuahang.quanao.repository.*;
import com.cuahang.quanao.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductVariantRepository variantRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final PromotionRepository promotionRepository;
    private final UserRepository userRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final PaymentProperties paymentProperties;

    /** Phí ship 30.000đ, miễn phí cho đơn từ 500.000đ. */
    public static final BigDecimal FREE_SHIPPING_THRESHOLD = BigDecimal.valueOf(500000);
    public static final BigDecimal SHIPPING_FEE = BigDecimal.valueOf(30000);

    /**
     * Máy trạng thái đơn hàng: trạng thái hiện tại → các trạng thái được phép chuyển tới.
     * Chặn các thao tác vô lý như DELIVERED → PENDING hay CANCELLED → SHIPPING.
     */
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);
    static {
        ALLOWED_TRANSITIONS.put(OrderStatus.PENDING_PAYMENT, EnumSet.of(OrderStatus.PENDING, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.PROCESSING, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.SHIPPING, EnumSet.of(OrderStatus.DELIVERED, OrderStatus.RETURNED));
        ALLOWED_TRANSITIONS.put(OrderStatus.DELIVERED, EnumSet.of(OrderStatus.RETURNED));
        ALLOWED_TRANSITIONS.put(OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(OrderStatus.RETURNED, EnumSet.noneOf(OrderStatus.class));
    }

    public static boolean canTransition(OrderStatus from, OrderStatus to) {
        return from != null && to != null && ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    /**
     * Tính số tiền giảm của một mã khuyến mãi: % (làm tròn, có trần maxDiscount) hoặc số tiền cố định.
     * Không bao giờ vượt quá tạm tính để tổng tiền không bị âm.
     */
    public static BigDecimal calculateDiscount(Promotion promo, BigDecimal subtotal) {
        BigDecimal discount;
        if (promo.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = subtotal.multiply(promo.getDiscountValue())
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            if (promo.getMaxDiscount() != null && discount.compareTo(promo.getMaxDiscount()) > 0) {
                discount = promo.getMaxDiscount();
            }
        } else {
            discount = promo.getDiscountValue();
        }
        return discount.min(subtotal).max(BigDecimal.ZERO);
    }

    /**
     * Lý do mã khuyến mãi KHÔNG dùng được cho đơn có tạm tính subtotal (null = dùng được).
     * Đây là nguồn quy tắc duy nhất: màn hình Checkout (validate) và lúc đặt hàng cùng gọi hàm này,
     * nên không thể xảy ra chuyện Checkout báo "áp dụng thành công" mà lúc đặt hàng lại không giảm.
     */
    public static String promotionProblem(Promotion promo, BigDecimal subtotal, LocalDateTime now) {
        if (!Boolean.TRUE.equals(promo.getIsActive())) return "Mã khuyến mãi đã bị vô hiệu hóa";
        if (now.isBefore(promo.getStartDate())) return "Mã khuyến mãi chưa có hiệu lực";
        if (now.isAfter(promo.getEndDate())) return "Mã khuyến mãi đã hết hạn";
        if (subtotal == null || subtotal.signum() < 0) return "Giá trị đơn hàng không hợp lệ";
        int used = promo.getUsedCount() != null ? promo.getUsedCount() : 0;
        if (promo.getUsageLimit() != null && used >= promo.getUsageLimit()) return "Mã khuyến mãi đã hết lượt sử dụng";
        BigDecimal minOrder = promo.getMinOrderAmount() != null ? promo.getMinOrderAmount() : BigDecimal.ZERO;
        if (subtotal.compareTo(minOrder) < 0) {
            return "Đơn hàng tối thiểu " + String.format(Locale.US, "%,d", minOrder.longValue()).replace(',', '.')
                + "đ để áp dụng mã này";
        }
        return null;
    }

    /** Mã khuyến mãi còn dùng được cho đơn có tạm tính subtotal hay không. */
    public static boolean isPromotionApplicable(Promotion promo, BigDecimal subtotal, LocalDateTime now) {
        return promotionProblem(promo, subtotal, now) == null;
    }

    /** Ảnh hiển thị cho một biến thể: ảnh của đúng màu đã chọn (imageIndex), nếu không có thì ảnh đầu tiên. */
    public static String variantImageUrl(ProductVariant variant) {
        Product p = variant != null ? variant.getProduct() : null;
        if (p == null || p.getImages() == null || p.getImages().isEmpty()) return null;
        Integer idx = variant.getImageIndex();
        int i = (idx != null && idx >= 0 && idx < p.getImages().size()) ? idx : 0;
        return p.getImages().get(i).getImageUrl();
    }

    /** Ghi một dòng lịch sử kho (xuất bán / hoàn kho) để số tồn luôn truy vết được. */
    private void logStock(ProductVariant variant, InventoryType type, int quantity, String note, User by) {
        inventoryLogRepository.save(InventoryLog.builder()
            .variant(variant).type(type).quantity(quantity).note(note).createdBy(by).build());
    }

    @Transactional
    public OrderResponse placeOrder(User user, OrderRequest request) {
        Address address = addressRepository.findById(request.addressId())
            .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ", request.addressId()));
        if (address.getUser() == null || !address.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Địa chỉ giao hàng không thuộc tài khoản của bạn");
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        // Nếu items == null → đặt hàng từ giỏ hàng (lấy toàn bộ CartItem của user)
        List<OrderRequest.OrderItemRequest> itemRequests;
        if (request.items() == null || request.items().isEmpty()) {
            List<CartItem> cartItems = cartItemRepository.findByUserId(user.getId());
            if (cartItems.isEmpty()) {
                throw new BadRequestException("Giỏ hàng trống, không thể đặt hàng");
            }
            itemRequests = cartItems.stream()
                .map(c -> new OrderRequest.OrderItemRequest(c.getVariant().getId(), c.getQuantity()))
                .toList();
        } else {
            itemRequests = request.items();
        }

        for (OrderRequest.OrderItemRequest item : itemRequests) {
            if (item.quantity() == null || item.quantity() < 1) {
                throw new BadRequestException("Số lượng sản phẩm phải lớn hơn 0");
            }
            // Khóa dòng tồn kho tới hết giao dịch → hai đơn đồng thời không bán vượt tồn
            ProductVariant variant = variantRepository.findByIdForUpdate(item.variantId())
                .orElseThrow(() -> new ResourceNotFoundException("Biến thể sản phẩm", item.variantId()));
            if (Boolean.FALSE.equals(variant.getIsActive()) || Boolean.FALSE.equals(variant.getProduct().getIsActive())) {
                throw new BadRequestException("Sản phẩm " + variant.getProduct().getName() + " đã ngừng kinh doanh");
            }

            if (variant.getStockQuantity() < item.quantity()) {
                throw new InsufficientStockException(
                    "Sản phẩm " + variant.getProduct().getName() + " (" + variant.getSize() + "/" + variant.getColor()
                    + ") chỉ còn " + variant.getStockQuantity() + " sản phẩm");
            }

            BigDecimal unitPrice = variant.getProduct().getSalePrice() != null
                ? variant.getProduct().getSalePrice() : variant.getProduct().getBasePrice();
            unitPrice = unitPrice.add(variant.getPriceAdjustment());
            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(item.quantity()));

            OrderItem orderItem = OrderItem.builder()
                .variant(variant)
                .productName(variant.getProduct().getName())
                .size(variant.getSize())
                .color(variant.getColor())
                .quantity(item.quantity())
                .unitPrice(unitPrice)
                .totalPrice(itemTotal)
                .build();
            orderItems.add(orderItem);
            subtotal = subtotal.add(itemTotal);

            // Deduct stock
            variant.setStockQuantity(variant.getStockQuantity() - item.quantity());
            variantRepository.save(variant);
        }

        // Calculate discount
        BigDecimal discount = BigDecimal.ZERO;
        String appliedCode = null;
        if (request.promotionCode() != null && !request.promotionCode().isBlank()) {
            String code = request.promotionCode().trim().toUpperCase();
            // Khóa mã để lượt dùng không vượt giới hạn khi nhiều khách dùng cùng lúc
            Promotion promo = promotionRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new BadRequestException("Mã khuyến mãi " + code + " không tồn tại"));
            String problem = promotionProblem(promo, subtotal, LocalDateTime.now());
            if (problem != null) {
                // Không âm thầm bỏ mã: khách phải biết đơn KHÔNG được giảm trước khi đặt
                throw new BadRequestException(problem + " (" + code + ")");
            }
            discount = calculateDiscount(promo, subtotal);
            promo.setUsedCount(promo.getUsedCount() != null ? promo.getUsedCount() + 1 : 1);
            promotionRepository.save(promo);
            appliedCode = promo.getCode();
        }

        BigDecimal shippingFee = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
            ? BigDecimal.ZERO : SHIPPING_FEE;
        BigDecimal total = subtotal.add(shippingFee).subtract(discount);

        String orderCode = "DH" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
            + java.util.UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        String shippingAddr = address.getStreetAddress() + ", " + address.getWard() + ", "
            + address.getDistrict() + ", " + address.getProvince();

        // Bank transfer orders start as PENDING_PAYMENT, COD orders start as PENDING
        PaymentMethod pm = request.paymentMethod() != null ? request.paymentMethod() : PaymentMethod.COD;
        OrderStatus initialStatus = (pm == PaymentMethod.BANK_TRANSFER)
            ? OrderStatus.PENDING_PAYMENT : OrderStatus.PENDING;

        if (pm == PaymentMethod.BALANCE) {
            BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
            if (currentBalance.compareTo(total) < 0) {
                throw new BadRequestException("Số dư tài khoản không đủ để thanh toán");
            }
            user.setBalance(currentBalance.subtract(total));
            userRepository.save(user);
            initialStatus = OrderStatus.PENDING;
        }

        Order order = Order.builder()
            .orderCode(orderCode).user(user)
            .receiverName(address.getReceiverName()).receiverPhone(address.getPhone())
            .shippingAddress(shippingAddr)
            .subtotal(subtotal).shippingFee(shippingFee)
            .discountAmount(discount).promotionCode(appliedCode).totalAmount(total)
            .status(initialStatus).note(request.note())
            .build();
        order = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.setItems(orderItems);

        Payment payment = Payment.builder()
            .order(order)
            .method(pm)
            .status(pm == PaymentMethod.BALANCE ? PaymentStatus.COMPLETED : PaymentStatus.PENDING)
            .amount(total)
            .paidAt(pm == PaymentMethod.BALANCE ? LocalDateTime.now() : null)
            .build();
        order.setPayment(payment);
        orderRepository.save(order);
        for (OrderItem item : orderItems) {
            logStock(item.getVariant(), InventoryType.EXPORT, item.getQuantity(), "Bán hàng – đơn " + orderCode, user);
        }

        // Clear cart items
        cartItemRepository.deleteByUserId(user.getId());

        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, User user, String cancelReason) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", orderId));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Bạn không có quyền hủy đơn hàng này");
        }
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Chỉ được hủy đơn hàng ở trạng thái chờ xác nhận hoặc chờ thanh toán");
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(cancelReason);

        refundOrMarkFailed(order);  // Đã thanh toán → hoàn tiền vào số dư; chưa → FAILED
        restoreStock(order, "Hoàn kho – khách hủy đơn " + order.getOrderCode());
        releasePromotion(order);    // Trả lại lượt dùng mã khuyến mãi
        orderRepository.save(order);
        return toResponse(order);
    }

    /** Cộng lại số lượng của từng dòng đơn vào tồn kho biến thể và ghi phiếu hoàn kho. */
    private void restoreStock(Order order, String note) {
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = item.getVariant();
            variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
            variantRepository.save(variant);
            logStock(variant, InventoryType.RETURN, item.getQuantity(), note, order.getUser());
        }
    }

    /** Đơn bị hủy trước khi giao → trả lại 1 lượt dùng cho mã khuyến mãi đã áp dụng. */
    private void releasePromotion(Order order) {
        if (order.getPromotionCode() == null) return;
        promotionRepository.findByCodeForUpdate(order.getPromotionCode()).ifPresent(promo -> {
            int used = promo.getUsedCount() != null ? promo.getUsedCount() : 0;
            promo.setUsedCount(Math.max(0, used - 1));
            promotionRepository.save(promo);
        });
    }

    /**
     * Tự hủy các đơn chuyển khoản quá hạn chưa thanh toán (tạo trước mốc cutoff) để trả hàng về kho
     * và trả lượt dùng mã. Được gọi định kỳ bởi OrderAutoCancelJob.
     */
    @Transactional
    public int cancelUnpaidOrdersCreatedBefore(LocalDateTime cutoff) {
        List<Order> expired = orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, cutoff);
        for (Order order : expired) {
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancelReason("Tự động hủy: quá hạn thanh toán chuyển khoản");
            refundOrMarkFailed(order);
            restoreStock(order, "Hoàn kho – đơn " + order.getOrderCode() + " quá hạn thanh toán");
            releasePromotion(order);
            orderRepository.save(order);
        }
        return expired.size();
    }

    /**
     * Đơn bị hủy/trả: nếu đã thanh toán thì hoàn tiền vào số dư tài khoản khách,
     * nếu chưa thanh toán thì đánh dấu giao dịch thất bại.
     */
    private void refundOrMarkFailed(Order order) {
        Payment payment = order.getPayment();
        if (payment == null) return;
        if (payment.getStatus() == PaymentStatus.COMPLETED) {
            BigDecimal refundAmount = order.getTotalAmount();
            User owner = order.getUser();
            BigDecimal currentBalance = owner.getBalance() != null ? owner.getBalance() : BigDecimal.ZERO;
            owner.setBalance(currentBalance.add(refundAmount));
            userRepository.save(owner);
            order.setRefundAmount(refundAmount);
            payment.setStatus(PaymentStatus.REFUNDED);
        } else if (payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.FAILED);
        }
    }

    @Transactional
    public OrderResponse changePaymentMethod(Long orderId, User user, PaymentMethod newMethod) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", orderId));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Bạn không có quyền thay đổi đơn hàng này");
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT && order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Chỉ được đổi phương thức thanh toán khi đơn đang chờ");
        }

        Payment payment = order.getPayment();
        // Đơn đã trả tiền (chuyển khoản / số dư) mà đổi phương thức sẽ làm mất khoản đã trả
        if (payment != null && payment.getStatus() == PaymentStatus.COMPLETED) {
            throw new BadRequestException("Đơn hàng đã được thanh toán, không thể đổi phương thức thanh toán");
        }
        if (payment != null) {
            payment.setMethod(newMethod);
            payment.setStatus(PaymentStatus.PENDING);
            payment.setTransactionId(null);
            payment.setPaidAt(null);
        }

        if (newMethod == PaymentMethod.BALANCE) {
            BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
            if (currentBalance.compareTo(order.getTotalAmount()) < 0) {
                throw new BadRequestException("Số dư tài khoản không đủ để thanh toán");
            }
            user.setBalance(currentBalance.subtract(order.getTotalAmount()));
            userRepository.save(user);
            order.setStatus(OrderStatus.PENDING);
            if (payment != null) {
                payment.setStatus(PaymentStatus.COMPLETED);
                payment.setPaidAt(LocalDateTime.now());
            }
        } else if (newMethod == PaymentMethod.COD) {
            order.setStatus(OrderStatus.PENDING);
        } else if (newMethod == PaymentMethod.BANK_TRANSFER) {
            order.setStatus(OrderStatus.PENDING_PAYMENT);
        }

        orderRepository.save(order);
        return toResponse(order);
    }

    public Map<String, Object> getBankInfo(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", orderId));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Bạn không có quyền xem thông tin này");
        }

        PaymentProperties.Bank bank = paymentProperties.getBank();
        String content = order.getOrderCode();
        String qrUrl = String.format(
            "https://img.vietqr.io/image/%s-%s-compact2.png?amount=%s&addInfo=%s&accountName=%s",
            bank.getBin(), bank.getAccountNumber(),
            order.getTotalAmount().toBigInteger().toString(),
            URLEncoder.encode(content, StandardCharsets.UTF_8),
            URLEncoder.encode(bank.getAccountName(), StandardCharsets.UTF_8)
        );

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("bankName", bank.getName());
        result.put("accountNumber", bank.getAccountNumber());
        result.put("accountName", bank.getAccountName());
        result.put("amount", order.getTotalAmount());
        result.put("content", content);
        result.put("qrUrl", qrUrl);
        result.put("orderId", order.getId());
        result.put("orderCode", order.getOrderCode());
        result.put("paymentStatus", order.getPayment() != null ? order.getPayment().getStatus().name() : "PENDING");
        return result;
    }

    public List<OrderResponse> getMyOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .stream().map(this::toResponse).toList();
    }

    public PagedResponse<OrderResponse> getAllOrders(OrderStatus status, int page, int size) {
        return searchOrders(null, status, page, size);
    }

    /** Admin tìm đơn theo mã đơn / tên người nhận / SĐT / email khách, kết hợp lọc trạng thái. */
    public PagedResponse<OrderResponse> searchOrders(String keyword, OrderStatus status, int page, int size) {
        Page<Order> orderPage = orderRepository.search(com.cuahang.quanao.util.SearchUtil.likePattern(keyword), status,
            PageRequest.of(page, size, Sort.by("createdAt").descending()));
        List<OrderResponse> content = orderPage.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(content, orderPage.getNumber(), orderPage.getSize(),
            orderPage.getTotalElements(), orderPage.getTotalPages(), orderPage.isLast());
    }

    public OrderResponse getOrder(Long id) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", id));
        return toResponse(order);
    }

    public OrderResponse getOrderForUser(Long id, User currentUser) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", id));
        boolean isStaff = currentUser.getRole() == Role.ADMIN || currentUser.getRole() == Role.STAFF;
        if (!isStaff && !order.getUser().getId().equals(currentUser.getId())) {
            // Trả 404 thay vì 403 để không lộ việc đơn hàng có tồn tại
            throw new ResourceNotFoundException("Đơn hàng", id);
        }
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", id));
        OrderStatus current = order.getStatus();
        if (!canTransition(current, newStatus)) {
            throw new BadRequestException("Không thể chuyển đơn hàng từ " + current + " sang " + newStatus);
        }
        Payment payment = order.getPayment();

        // Hủy / trả hàng → hoàn tiền (nếu đã thanh toán) và trả lại tồn kho, với MỌI phương thức thanh toán
        if (newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.RETURNED) {
            refundOrMarkFailed(order);
            restoreStock(order, (newStatus == OrderStatus.CANCELLED ? "Hoàn kho – cửa hàng hủy đơn " : "Nhập lại hàng trả – đơn ")
                + order.getOrderCode());
            if (newStatus == OrderStatus.CANCELLED) releasePromotion(order);
        }

        // Admin xác nhận đã nhận chuyển khoản thủ công (PENDING_PAYMENT → PENDING)
        if (current == OrderStatus.PENDING_PAYMENT && newStatus == OrderStatus.PENDING
                && payment != null && payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setPaidAt(LocalDateTime.now());
        }

        // Giao thành công → đơn COD coi như đã thu tiền
        if (newStatus == OrderStatus.DELIVERED && payment != null && payment.getStatus() != PaymentStatus.COMPLETED) {
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setPaidAt(LocalDateTime.now());
        }

        order.setStatus(newStatus);
        orderRepository.save(order);
        return toResponse(order);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> items = order.getItems() != null
            ? order.getItems().stream().map(i -> {
                Product p = i.getVariant() != null ? i.getVariant().getProduct() : null;
                String imageUrl = variantImageUrl(i.getVariant());
                return new OrderResponse.OrderItemResponse(
                    i.getId(), i.getProductName(), i.getSize(), i.getColor(),
                    i.getQuantity(), i.getUnitPrice(), i.getTotalPrice(),
                    p != null ? p.getId() : null,
                    p != null ? p.getSlug() : null,
                    imageUrl
                );
            }).toList() : List.of();

        OrderResponse.PaymentResponse paymentResp = order.getPayment() != null
            ? new OrderResponse.PaymentResponse(
                order.getPayment().getMethod().name(), order.getPayment().getStatus().name(),
                order.getPayment().getAmount(), order.getPayment().getTransactionId()
            ) : null;

        return new OrderResponse(
            order.getId(), order.getOrderCode(), order.getReceiverName(), order.getReceiverPhone(),
            order.getShippingAddress(), order.getSubtotal(), order.getShippingFee(),
            order.getDiscountAmount(), order.getTotalAmount(), order.getStatus().name(),
            order.getNote(), order.getCancelReason(), items, paymentResp,
            order.getUser().getFullName(), order.getUser().getEmail(), order.getCreatedAt(),
            order.getRefundAmount()
        );
    }
}
