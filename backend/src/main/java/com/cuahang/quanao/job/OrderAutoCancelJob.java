package com.cuahang.quanao.job;

import com.cuahang.quanao.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Tác vụ định kỳ: đơn chuyển khoản để quá hạn (mặc định 24 giờ) mà chưa thanh toán thì tự hủy,
 * trả hàng về kho và trả lượt dùng mã. Tránh hàng bị "giữ chỗ" mãi bởi đơn không bao giờ thanh toán.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderAutoCancelJob {

    private final OrderService orderService;

    @Value("${app.order.payment-timeout-hours:24}")
    private long paymentTimeoutHours;

    @Scheduled(initialDelayString = "${app.order.auto-cancel-initial-delay-ms:60000}",
               fixedDelayString = "${app.order.auto-cancel-interval-ms:600000}")
    public void cancelExpiredUnpaidOrders() {
        int n = orderService.cancelUnpaidOrdersCreatedBefore(LocalDateTime.now().minusHours(paymentTimeoutHours));
        if (n > 0) log.info("Đã tự hủy {} đơn chuyển khoản quá hạn thanh toán ({} giờ)", n, paymentTimeoutHours);
    }
}
