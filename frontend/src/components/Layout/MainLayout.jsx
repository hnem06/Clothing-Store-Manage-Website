import { Outlet, Link, useNavigate } from 'react-router-dom';
import { Badge, Button, Dropdown, Space, Typography } from 'antd';
import { ShoppingCartOutlined, UserOutlined, LogoutOutlined, HistoryOutlined, DashboardOutlined } from '@ant-design/icons';
import { useAuth } from '../../context/AuthContext';

const { Text } = Typography;

export default function MainLayout() {
  const { user, logout, isAdmin, isStaff } = useAuth();
  const navigate = useNavigate();

  const userMenuItems = user ? [
    { key: 'name', label: <Text strong>{user.fullName}</Text>, disabled: true },
    { type: 'divider' },
    { key: 'orders', label: 'Đơn hàng', icon: <HistoryOutlined />, onClick: () => navigate('/orders') },
    ...(isAdmin || isStaff ? [{ key: 'admin', label: 'Quản trị', icon: <DashboardOutlined />, onClick: () => navigate('/admin') }] : []),
    { type: 'divider' },
    { key: 'logout', label: 'Đăng xuất', icon: <LogoutOutlined />, danger: true, onClick: () => { logout(); navigate('/'); } }
  ] : [];

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <nav className="navbar">
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', width: '100%', maxWidth: 1200, margin: '0 auto' }}>
          <Link to="/" style={{ textDecoration: 'none', display: 'flex', alignItems: 'center', gap: 8 }}>
            <span style={{ fontSize: 28, fontWeight: 800, background: 'linear-gradient(135deg, #6C5CE7, #A29BFE)', WebkitBackgroundClip: 'text', WebkitTextFillColor: 'transparent' }}>
              ✦ FASHION
            </span>
          </Link>
          <Space size={24}>
            <Link to="/shop" style={{ color: '#2D3436', textDecoration: 'none', fontWeight: 500, fontSize: '0.95rem' }}>Cửa hàng</Link>
            {user ? (
              <>
                <Link to="/cart">
                  <Badge count={0} size="small">
                    <ShoppingCartOutlined style={{ fontSize: 22, color: '#2D3436' }} />
                  </Badge>
                </Link>
                <Dropdown menu={{ items: userMenuItems }} placement="bottomRight" trigger={['click']}>
                  <Button type="text" shape="circle" icon={<UserOutlined />} style={{ background: '#f0f0f0' }} />
                </Dropdown>
              </>
            ) : (
              <Space>
                <Button onClick={() => navigate('/login')}>Đăng nhập</Button>
                <Button type="primary" onClick={() => navigate('/register')}>Đăng ký</Button>
              </Space>
            )}
          </Space>
        </div>
      </nav>
      <main style={{ flex: 1 }}>
        <Outlet />
      </main>
      <footer className="footer">
        <div className="container">
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 40 }}>
            <div>
              <h3 style={{ marginBottom: 16, fontSize: '1.3rem' }}>✦ FASHION</h3>
              <p style={{ color: '#b2bec3', lineHeight: 1.8 }}>Thời trang chất lượng cao, phong cách hiện đại dành cho bạn.</p>
            </div>
            <div>
              <h4 style={{ marginBottom: 16 }}>Liên kết</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <Link to="/shop">Cửa hàng</Link>
                <Link to="/orders">Đơn hàng</Link>
              </div>
            </div>
            <div>
              <h4 style={{ marginBottom: 16 }}>Liên hệ</h4>
              <p style={{ color: '#b2bec3', lineHeight: 1.8 }}>📍 123 Nguyễn Huệ, Q.1, TP.HCM</p>
              <p style={{ color: '#b2bec3' }}>📞 0901 234 567</p>
              <p style={{ color: '#b2bec3' }}>✉️ info@fashion.vn</p>
            </div>
          </div>
          <div style={{ borderTop: '1px solid #636e72', marginTop: 32, paddingTop: 20, textAlign: 'center', color: '#b2bec3', fontSize: '0.85rem' }}>
            © 2026 FASHION Store. All rights reserved.
          </div>
        </div>
      </footer>
    </div>
  );
}
