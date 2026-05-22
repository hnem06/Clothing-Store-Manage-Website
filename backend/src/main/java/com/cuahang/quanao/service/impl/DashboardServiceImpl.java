package com.cuahang.quanao.service.impl;

import com.cuahang.quanao.dto.response.DashboardStats;
import com.cuahang.quanao.enums.OrderStatus;
import com.cuahang.quanao.enums.Role;
import com.cuahang.quanao.repository.*;
import com.cuahang.quanao.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public DashboardStats getStats() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        BigDecimal todayRevenue = orderRepository.calculateRevenue(todayStart, todayEnd);
        BigDecimal monthRevenue = orderRepository.calculateRevenue(monthStart, todayEnd);
        Long totalOrders = orderRepository.count();
        Long pendingOrders = orderRepository.countByStatus(OrderStatus.PENDING);
        Long totalProducts = productRepository.countByIsActiveTrue();
        Long totalCustomers = userRepository.countByRole(Role.CUSTOMER);

        // Revenue chart for last 7 days
        List<DashboardStats.RevenueByDay> chart = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.atTime(LocalTime.MAX);
            BigDecimal revenue = orderRepository.calculateRevenue(start, end);
            Long count = orderRepository.countOrdersBetween(start, end);
            chart.add(new DashboardStats.RevenueByDay(date.toString(), revenue, count));
        }

        return new DashboardStats(todayRevenue, monthRevenue, totalOrders,
            pendingOrders, totalProducts, totalCustomers, chart);
    }
}
