import { Outlet, Link, useNavigate } from 'react-router-dom';
import { Badge, Button, Dropdown, Space, Typography } from 'antd';
import { ShoppingCartOutlined, UserOutlined, LogoutOutlined, HistoryOutlined, DashboardOutlined, WalletOutlined, ProfileOutlined, HeartOutlined } from '@ant-design/icons';
import { useAuth } from '../../context/AuthContext';
import { useCart } from '../../context/CartContext';
import { formatVND } from '../../utils/helpers';
import { useSettings } from '../../context/SettingContext';

const { Text } = Typography;

export default function MainLayout() {
  const { user, logout, isAdmin, isStaff } = useAuth();
  const { cartCount } = useCart();
  const { settings } = useSettings();
  const navigate = useNavigate();

  const userMenuItems = user ? [
    { key: 'name', label: <Text strong>{user.fullName}</Text>, disabled: true },
    { type: 'divider' },
    { key: 'profile', label: 'Tài khoản', icon: <ProfileOutlined />, onClick: () => navigate('/profile') },
    { key: 'wishlist', label: 'Yêu thích', icon: <HeartOutlined />, onClick: () => navigate('/wishlist') },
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
            <span style={{ fontSize: 28, fontWeight: 800, background: 'linear-gradient(135deg, #000000, #4c4546)', WebkitBackgroundClip: 'text', WebkitTextFillColor: 'transparent' }}>
              FASHION
            </span>
          </Link>
          <Space size={24}>
            <Link to="/products" style={{ color: '#000000', textDecoration: 'none', fontWeight: 500, fontSize: '0.95rem' }}>Tất cả sản phẩm</Link>
            {user ? (
              <>
                {/* Balance display */}
                {user.balance > 0 && (
                  <div style={{
                    display: 'flex', alignItems: 'center', gap: 6,
                    background: 'linear-gradient(135deg, #1b1b1b, #000000)',
                    padding: '4px 12px', borderRadius: 20,
                    cursor: 'default', userSelect: 'none'
                  }}>
                    <WalletOutlined style={{ color: 'white', fontSize: 14 }} />
                    <span style={{ color: 'white', fontWeight: 600, fontSize: '0.85rem' }}>
                      {formatVND(user.balance)}
                    </span>
                  </div>
                )}
                <Link to="/cart">
                  <Badge count={cartCount} size="small" overflowCount={99}>
                    <ShoppingCartOutlined style={{ fontSize: 22, color: '#000000' }} />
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
              <h3 style={{ marginBottom: 16, fontSize: '1.3rem' }}>FASHION</h3>
              <p style={{ color: '#b2bec3', lineHeight: 1.8 }}>Thời trang chất lượng cao, phong cách hiện đại dành cho bạn.</p>
            </div>
            <div>
              <h4 style={{ marginBottom: 16 }}>Liên kết Mạng Xã Hội</h4>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <Link to={settings?.facebookLink || "#"} target="_blank" rel="noopener noreferrer">Facebook</Link>
                <Link to={settings?.instagramLink || "#"} target="_blank" rel="noopener noreferrer">Instagram</Link>
                <Link to={settings?.tiktokLink || "#"} target="_blank" rel="noopener noreferrer">Tiktok</Link>
              </div>
            </div>
            <div>
              <h4 style={{ marginBottom: 16 }}>Liên hệ</h4>
              <p style={{ color: '#b2bec3', lineHeight: 1.8 }}>{settings?.address || 'Chưa thiết lập'}</p>
              <p style={{ color: '#b2bec3' }}>{settings?.hotline || 'Chưa thiết lập'}</p>
              <p style={{ color: '#b2bec3' }}>{settings?.email || 'Chưa thiết lập'}</p>
            </div>
          </div>
          <div style={{ borderTop: '1px solid #636e72', marginTop: 32, paddingTop: 20, textAlign: 'center', color: '#b2bec3', fontSize: '0.85rem' }}>
            {settings?.copyrightText || 'Chưa thiết lập'}
          </div>
        </div>
      </footer>
    </div>
  );
}

