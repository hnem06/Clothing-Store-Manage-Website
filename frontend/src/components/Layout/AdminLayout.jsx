import { Outlet, Link, useNavigate, useLocation } from 'react-router-dom';
import { Layout, Menu } from 'antd';
import { useAuth } from '../../context/AuthContext';
import { DashboardOutlined, ShoppingOutlined, OrderedListOutlined, ArrowLeftOutlined, AppstoreOutlined, TeamOutlined, SettingOutlined, TagOutlined, StarOutlined, ContainerOutlined } from '@ant-design/icons';

const { Sider, Content, Header } = Layout;

export default function AdminLayout() {
  const navigate = useNavigate();
  const location = useLocation();

  const { isAdmin } = useAuth();

  // adminOnly: các mục backend chỉ cho ADMIN (STAFF gọi sẽ bị 403) → ẩn với nhân viên
  const allMenuItems = [
    { key: '/admin', icon: <DashboardOutlined />, label: 'Dashboard', adminOnly: true },
    { key: '/admin/products', icon: <ShoppingOutlined />, label: 'Sản phẩm' },
    { key: '/admin/categories', icon: <AppstoreOutlined />, label: 'Danh mục' },
    { key: '/admin/orders', icon: <OrderedListOutlined />, label: 'Đơn hàng' },
    { key: '/admin/promotions', icon: <TagOutlined />, label: 'Khuyến mãi', adminOnly: true },
    { key: '/admin/users', icon: <TeamOutlined />, label: 'Người dùng', adminOnly: true },
    { key: '/admin/reviews', icon: <StarOutlined />, label: 'Đánh giá' },
    { key: '/admin/inventory', icon: <ContainerOutlined />, label: 'Kho hàng' },
    { key: '/admin/settings', icon: <SettingOutlined />, label: 'Cấu hình', adminOnly: true },
  ];
  const menuItems = allMenuItems
    .filter(item => isAdmin || !item.adminOnly)
    .map(({ adminOnly, ...item }) => item);

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider width={240} theme="light" style={{ boxShadow: '2px 0 8px rgba(0,0,0,0.06)' }}>
        <div style={{ padding: '20px 24px', borderBottom: '1px solid #f0f0f0' }}>
          <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: 8, textDecoration: 'none' }}>
            <ArrowLeftOutlined style={{ color: '#000000' }} />
            <span style={{ fontWeight: 700, fontSize: '1.1rem', background: 'linear-gradient(135deg, #000000, #4c4546)', WebkitBackgroundClip: 'text', WebkitTextFillColor: 'transparent' }}>
              Admin Panel
            </span>
          </Link>
        </div>
        <Menu
          mode="inline"
          selectedKeys={[location.pathname]}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
          style={{ borderRight: 'none', marginTop: 8 }}
        />
      </Sider>
      <Layout>
        <Content style={{ padding: 24, background: '#F8F9FA' }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
