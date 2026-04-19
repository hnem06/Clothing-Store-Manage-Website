package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.request.OrderRequest;
import com.cuahang.quanao.dto.response.OrderResponse;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.entity.*;
import com.cuahang.quanao.enums.*;
import com.cuahang.quanao.exception.*;
import com.cuahang.quanao.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl {

    private final OrderRepository orderRepository;
    private final ProductVariantRepository variantRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final PromotionRepository promotionRepository;
    private static final AtomicLong ORDER_COUNTER = new AtomicLong(1);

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
                .size(variant.getSize().name())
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
            if (promo != null && promo.getIsActive() && LocalDateTime.now().isBefore(promo.getEndDate())
                && LocalDateTime.now().isAfter(promo.getStartDate())
                && subtotal.compareTo(promo.getMinOrderAmount()) >= 0) {
                if (promo.getDiscountType() == DiscountType.PERCENTAGE) {
                    discount = subtotal.multiply(promo.getDiscountValue()).divide(BigDecimal.valueOf(100));
                    if (promo.getMaxDiscount() != null && discount.compareTo(promo.getMaxDiscount()) > 0) {
                        discount = promo.getMaxDiscount();
                    }
                } else {
                    discount = promo.getDiscountValue();
                }
                promo.setUsedCount(promo.getUsedCount() + 1);
                promotionRepository.save(promo);
            }
        }

        BigDecimal shippingFee = subtotal.compareTo(BigDecimal.valueOf(500000)) >= 0
            ? BigDecimal.ZERO : BigDecimal.valueOf(30000);
        BigDecimal total = subtotal.add(shippingFee).subtract(discount);

        String orderCode = "DH-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
            + "-" + String.format("%03d", ORDER_COUNTER.getAndIncrement());

        String shippingAddr = address.getStreetAddress() + ", " + address.getWard() + ", "
            + address.getDistrict() + ", " + address.getProvince();

        Order order = Order.builder()
            .orderCode(orderCode).user(user)
            .receiverName(address.getReceiverName()).receiverPhone(address.getPhone())
            .shippingAddress(shippingAddr)
            .subtotal(subtotal).shippingFee(shippingFee)
            .discountAmount(discount).totalAmount(total)
            .status(OrderStatus.PENDING).note(request.note())
            .build();
        order = orderRepository.save(order);

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.setItems(orderItems);

        Payment payment = Payment.builder()
            .order(order)
            .method(request.paymentMethod() != null ? request.paymentMethod() : PaymentMethod.COD)
            .status(PaymentStatus.PENDING)
            .amount(total).build();
        order.setPayment(payment);
        orderRepository.save(order);

        // Clear cart items
        cartItemRepository.deleteByUserId(user.getId());

        return toResponse(order);
    }

    public OrderResponse cancelOrder(Long orderId, User user) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn hàng", orderId));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BadRequestException("Bạn không có quyền hủy đơn hàng này");
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Chỉ được hủy đơn hàng ở trạng thái chờ xác nhận");
        }
        order.setStatus(OrderStatus.CANCELLED);
        // Return stock
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = item.getVariant();
            variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
            variantRepository.save(variant);
        }
        orderRepository.save(order);
        return toResponse(order);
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
            ? order.getItems().stream().map(i -> new OrderResponse.OrderItemResponse(
                i.getId(), i.getProductName(), i.getSize(), i.getColor(),
                i.getQuantity(), i.getUnitPrice(), i.getTotalPrice()
            )).toList() : List.of();

        OrderResponse.PaymentResponse paymentResp = order.getPayment() != null
            ? new OrderResponse.PaymentResponse(
                order.getPayment().getMethod().name(), order.getPayment().getStatus().name(),
                order.getPayment().getAmount(), order.getPayment().getTransactionId()
            ) : null;

        return new OrderResponse(
            order.getId(), order.getOrderCode(), order.getReceiverName(), order.getReceiverPhone(),
            order.getShippingAddress(), order.getSubtotal(), order.getShippingFee(),
            order.getDiscountAmount(), order.getTotalAmount(), order.getStatus().name(),
            order.getNote(), items, paymentResp,
            order.getUser().getFullName(), order.getUser().getEmail(), order.getCreatedAt()
        );
    }
}
