package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.config.Web2mProperties;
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
    private final Web2mProperties web2mProperties;

    @Transactional
    public OrderResponse placeOrder(User user, OrderRequest request) {
        Address address = addressRepository.findById(request.addressId())
            .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ", request.addressId()));

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderRequest.OrderItemRequest item : request.items()) {
            ProductVariant variant = variantRepository.findById(item.variantId())
                .orElseThrow(() -> new ResourceNotFoundException("Biến thể sản phẩm", item.variantId()));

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
        if (request.promotionCode() != null && !request.promotionCode().isBlank()) {
            Promotion promo = promotionRepository.findByCode(request.promotionCode()).orElse(null);
            if (promo != null && Boolean.TRUE.equals(promo.getIsActive())
                && LocalDateTime.now().isBefore(promo.getEndDate())
                && LocalDateTime.now().isAfter(promo.getStartDate())
                && subtotal.compareTo(promo.getMinOrderAmount() != null ? promo.getMinOrderAmount() : BigDecimal.ZERO) >= 0
                && (promo.getUsageLimit() == null || promo.getUsedCount() < promo.getUsageLimit())) {
                if (promo.getDiscountType() == DiscountType.PERCENTAGE) {
                    discount = subtotal.multiply(promo.getDiscountValue()).divide(BigDecimal.valueOf(100));
                    if (promo.getMaxDiscount() != null && discount.compareTo(promo.getMaxDiscount()) > 0) {
                        discount = promo.getMaxDiscount();
                    }
                } else {
                    discount = promo.getDiscountValue();
                }
                promo.setUsedCount(promo.getUsedCount() != null ? promo.getUsedCount() + 1 : 1);
                promotionRepository.save(promo);
            }
        }

        BigDecimal shippingFee = subtotal.compareTo(BigDecimal.valueOf(500000)) >= 0
            ? BigDecimal.ZERO : BigDecimal.valueOf(30000);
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
            .discountAmount(discount).totalAmount(total)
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

        // Refund to balance if payment was completed
        if (order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.COMPLETED) {
            BigDecimal refundAmount = order.getTotalAmount();
            BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
            user.setBalance(currentBalance.add(refundAmount));
            userRepository.save(user);
            order.setRefundAmount(refundAmount);
            order.getPayment().setStatus(PaymentStatus.REFUNDED);
        } else if (order.getPayment() != null) {
            order.getPayment().setStatus(PaymentStatus.FAILED);
        }

        // Return stock
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = item.getVariant();
            variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
            variantRepository.save(variant);
        }
        orderRepository.save(order);
        return toResponse(order);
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

        Web2mProperties.Bank bank = web2mProperties.getBank();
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
        Page<Order> orderPage;
        if (status != null) {
            orderPage = orderRepository.findByStatus(status, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        } else {
            orderPage = orderRepository.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        }
        List<OrderResponse> content = orderPage.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(content, orderPage.getNumber(), orderPage.getSize(),
            orderPage.getTotalElements(), orderPage.getTotalPages(), orderPage.isLast());
    }

    public OrderResponse getOrder(Long id) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", id));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", id));

        // Admin cancels order → refund if payment was completed
        if (newStatus == OrderStatus.CANCELLED
                && order.getPayment() != null
                && order.getPayment().getStatus() == PaymentStatus.COMPLETED) {
            BigDecimal refundAmount = order.getTotalAmount();
            User owner = order.getUser();
            BigDecimal currentBalance = owner.getBalance() != null ? owner.getBalance() : BigDecimal.ZERO;
            owner.setBalance(currentBalance.add(refundAmount));
            userRepository.save(owner);
            order.setRefundAmount(refundAmount);
            order.getPayment().setStatus(PaymentStatus.REFUNDED);
            // Return stock
            for (OrderItem item : order.getItems()) {
                ProductVariant variant = item.getVariant();
                variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
                variantRepository.save(variant);
            }
        }

        order.setStatus(newStatus);
        if (newStatus == OrderStatus.DELIVERED && order.getPayment() != null) {
            order.getPayment().setStatus(PaymentStatus.COMPLETED);
            order.getPayment().setPaidAt(LocalDateTime.now());
        }
        orderRepository.save(order);
        return toResponse(order);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> items = order.getItems() != null
            ? order.getItems().stream().map(i -> {
                Product p = i.getVariant() != null ? i.getVariant().getProduct() : null;
                String imageUrl = null;
                if (p != null && p.getImages() != null && !p.getImages().isEmpty()) {
                    imageUrl = p.getImages().get(0).getImageUrl();
                }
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
