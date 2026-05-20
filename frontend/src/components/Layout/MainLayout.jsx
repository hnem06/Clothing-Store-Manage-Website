import { Outlet, Link, useNavigate, useLocation } from 'react-router-dom';
import { Badge, Button, Dropdown, Typography } from 'antd';
import { ShoppingCartOutlined, UserOutlined, LogoutOutlined, HistoryOutlined, DashboardOutlined, ProfileOutlined, HeartOutlined } from '@ant-design/icons';
import { useAuth } from '../../context/AuthContext';
import { useSettings } from '../../context/SettingContext';

const { Text } = Typography;

export default function MainLayout() {
  const { user, logout, isAdmin, isStaff } = useAuth();
  const { settings } = useSettings();
  const navigate = useNavigate();
  const location = useLocation();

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
      <div className="announcement-bar">Miễn phí vận chuyển cho đơn từ 500.000đ. Đổi trả trong 30 ngày.</div>

      <header className="navbar" id="navbar">
        <div className="navbar-inner">
          <Link to="/" className="logo">FASHION</Link>

          <ul className="menu">
            <li><Link to="/products">Cửa hàng</Link></li>
            <li><Link to="/products?sort=newest">Hàng mới</Link></li>
            <li><Link to="/products?sort=popular">Bán chạy</Link></li>
            <li><Link to="/products?gender=MALE">Nam</Link></li>
            <li><Link to="/products?gender=FEMALE">Nữ</Link></li>
            <li><Link to="/products">Unisex</Link></li>
            <li><Link to="/products?sale=true" className="sale">Outlet</Link></li>
          </ul>

          <div className="nav-actions">
            {user ? (
              <>
                <Link to="/cart" className="icon-btn">
                  <Badge count={0} size="small">
                    <ShoppingCartOutlined style={{ fontSize: 20, color: 'var(--text)' }} />
                  </Badge>
                </Link>
                <Dropdown menu={{ items: userMenuItems }} placement="bottomRight" trigger={['click']}>
                  <Button type="text" shape="circle" icon={<UserOutlined />} style={{ border: '1px solid var(--border)', color: 'var(--primary)' }} />
                </Dropdown>
              </>
            ) : (
              <Button className="btn btn-outline nav-login" onClick={() => navigate('/login')}>Đăng nhập</Button>
            )}
          </div>
        </div>
      </header>

      <main style={{ flex: 1 }} key={location.pathname}>
        <Outlet />
      </main>

      <footer className="footer">
        <div className="container">
          <p className="footer-note">Giá và khuyến mãi có thể thay đổi theo thời điểm. Hình ảnh chỉ mang tính minh họa.</p>
          <div className="footer-grid">
            <div>
              <h4>Fashion</h4>
              <p>Hotline: {settings?.hotline || 'Chưa thiết lập'}</p>
              <p>Email: {settings?.email || 'Chưa thiết lập'}</p>
            </div>
            <div>
              <h4>Hỗ trợ</h4>
              <p><Link to="#">Chính sách đổi trả</Link></p>
              <p><Link to="#">Chính sách vận chuyển</Link></p>
            </div>
            <div>
              <h4>Kết nối</h4>
              <p><Link to={settings?.facebookLink || '#'} target="_blank" rel="noopener noreferrer">Facebook</Link></p>
              <p><Link to={settings?.instagramLink || '#'} target="_blank" rel="noopener noreferrer">Instagram</Link></p>
              <p><Link to={settings?.tiktokLink || '#'} target="_blank" rel="noopener noreferrer">TikTok</Link></p>
            </div>
          </div>
        </div>
      </footer>
    </div>
  );
}
