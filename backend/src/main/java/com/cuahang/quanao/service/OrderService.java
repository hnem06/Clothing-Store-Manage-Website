package com.cuahang.quanao.service;

import com.cuahang.quanao.dto.request.OrderRequest;
import com.cuahang.quanao.dto.response.OrderResponse;
import com.cuahang.quanao.dto.response.PagedResponse;
import com.cuahang.quanao.entity.User;
import com.cuahang.quanao.enums.OrderStatus;
import com.cuahang.quanao.enums.PaymentMethod;

import java.util.List;
import java.util.Map;

public interface OrderService {
    OrderResponse placeOrder(User user, OrderRequest request);
    OrderResponse cancelOrder(Long orderId, User user, String cancelReason);
    OrderResponse changePaymentMethod(Long orderId, User user, PaymentMethod newMethod);
    Map<String, Object> getBankInfo(Long orderId, User user);
    List<OrderResponse> getMyOrders(Long userId);
    PagedResponse<OrderResponse> getAllOrders(OrderStatus status, int page, int size);
    /** Admin tìm đơn theo từ khóa (mã đơn, người nhận, SĐT, email) và trạng thái. */
    PagedResponse<OrderResponse> searchOrders(String keyword, OrderStatus status, int page, int size);
    /** Tự hủy đơn chuyển khoản chưa thanh toán tạo trước cutoff; trả về số đơn đã hủy. */
    int cancelUnpaidOrdersCreatedBefore(java.time.LocalDateTime cutoff);
    OrderResponse getOrder(Long id);
    /** Xem chi tiết đơn: chủ đơn hoặc ADMIN/STAFF mới được xem. */
    OrderResponse getOrderForUser(Long id, User currentUser);
    OrderResponse updateStatus(Long id, OrderStatus newStatus);
}
