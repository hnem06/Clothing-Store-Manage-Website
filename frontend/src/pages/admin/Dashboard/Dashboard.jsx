import { useState, useEffect } from 'react';
import { Row, Col, Spin, Card } from 'antd';
import { ShoppingOutlined, DollarOutlined, TeamOutlined, ClockCircleOutlined, RiseOutlined } from '@ant-design/icons';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, AreaChart, Area } from 'recharts';
import { getDashboardStats } from '../../../api/dashboardApi';
import { formatVND } from '../../../utils/helpers';

export default function Dashboard() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    getDashboardStats().then(r => setStats(r.data.data)).finally(() => setLoading(false));
  }, []);

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  const statCards = [
    { title: "Doanh thu hôm nay", value: formatVND(stats?.todayRevenue), icon: <DollarOutlined />, color: '#6C5CE7', bg: 'linear-gradient(135deg, #6C5CE7, #A29BFE)' },
    { title: "Doanh thu tháng", value: formatVND(stats?.monthRevenue), icon: <RiseOutlined />, color: '#00CEC9', bg: 'linear-gradient(135deg, #00CEC9, #81ECEC)' },
    { title: "Tổng đơn hàng", value: stats?.totalOrders, icon: <ShoppingOutlined />, color: '#FD79A8', bg: 'linear-gradient(135deg, #FD79A8, #FDCB6E)' },
    { title: "Đơn chờ xử lý", value: stats?.pendingOrders, icon: <ClockCircleOutlined />, color: '#FDCB6E', bg: 'linear-gradient(135deg, #FDCB6E, #F8EFBA)' },
    { title: "Sản phẩm", value: stats?.totalProducts, icon: <ShoppingOutlined />, color: '#00B894', bg: 'linear-gradient(135deg, #00B894, #55EFC4)' },
    { title: "Khách hàng", value: stats?.totalCustomers, icon: <TeamOutlined />, color: '#0984E3', bg: 'linear-gradient(135deg, #0984E3, #74B9FF)' },
  ];

  return (
    <div>
      <h1 style={{ fontSize: '1.5rem', fontWeight: 700, marginBottom: 24 }}>📊 Dashboard</h1>

      <Row gutter={[16, 16]} style={{ marginBottom: 32 }}>
        {statCards.map((card, i) => (
          <Col xs={12} md={8} lg={4} key={i}>
            <div className="stat-card" style={{ position: 'relative', overflow: 'hidden' }}>
              <div style={{ position: 'absolute', top: -10, right: -10, width: 60, height: 60, borderRadius: '50%', background: card.bg, opacity: 0.15 }} />
              <div style={{ fontSize: 24, color: card.color, marginBottom: 8 }}>{card.icon}</div>
              <div className="value" style={{ color: card.color }}>{card.value}</div>
              <div className="label">{card.title}</div>
            </div>
          </Col>
        ))}
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={24}>
          <Card title="📈 Doanh thu 7 ngày qua" style={{ borderRadius: 12 }}>
            <ResponsiveContainer width="100%" height={300}>
              <AreaChart data={stats?.revenueChart || []}>
                <defs>
                  <linearGradient id="colorRevenue" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#6C5CE7" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#6C5CE7" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                <XAxis dataKey="date" tick={{ fontSize: 12 }} />
                <YAxis tick={{ fontSize: 12 }} tickFormatter={v => `${(v / 1000000).toFixed(1)}M`} />
                <Tooltip formatter={(value) => formatVND(value)} />
                <Area type="monotone" dataKey="revenue" stroke="#6C5CE7" fill="url(#colorRevenue)" strokeWidth={2} />
              </AreaChart>
            </ResponsiveContainer>
          </Card>
        </Col>
      </Row>
    </div>
  );
}
