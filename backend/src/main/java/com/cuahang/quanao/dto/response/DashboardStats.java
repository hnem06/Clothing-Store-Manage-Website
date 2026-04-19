package com.cuahang.quanao.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record DashboardStats(
    BigDecimal todayRevenue, BigDecimal monthRevenue,
    Long totalOrders, Long pendingOrders,
    Long totalProducts, Long totalCustomers,
    List<RevenueByDay> revenueChart
) {
    public record RevenueByDay(String date, BigDecimal revenue, Long orderCount) {}
}
