import { Routes, Route, Navigate } from 'react-router-dom';
import { Spin } from 'antd';
import { useAuth } from './context/AuthContext';
import MainLayout from './components/Layout/MainLayout';
import AdminLayout from './components/Layout/AdminLayout';
import Home from './pages/Home/Home';
import Shop from './pages/Shop/Shop';
import ProductDetail from './pages/ProductDetail/ProductDetail';
import CartPage from './pages/Cart/CartPage';
import Checkout from './pages/Checkout/Checkout';
import Login from './pages/Login/Login';
import Register from './pages/Register/Register';
import ForgotPassword from './pages/ForgotPassword/ForgotPassword';
import ResetPassword from './pages/ResetPassword/ResetPassword';
import OrderHistory from './pages/OrderHistory/OrderHistory';
import PaymentWaiting from './pages/Payment/PaymentWaiting';
import Profile from './pages/Profile/Profile';
import Wishlist from './pages/Wishlist/Wishlist';
import Dashboard from './pages/admin/Dashboard/Dashboard';
import AdminProducts from './pages/admin/Products/AdminProducts';
import AdminOrders from './pages/admin/Orders/AdminOrders';
import AdminCategories from './pages/admin/Categories/AdminCategories';
import AdminUsers from './pages/admin/Users/AdminUsers';

// Trang chỉ dành cho ADMIN trong khu quản trị: STAFF được chuyển sang trang Đơn hàng
function AdminOnly({ children }) {
  const { user } = useAuth();
  if (user?.role !== 'ADMIN') return <Navigate to="/admin/orders" replace />;
  return children;
}

function ProtectedRoute({ children, adminOnly = false }) {
  const { user, loading } = useAuth();
  if (loading) return <div style={{ display: 'flex', justifyContent: 'center', padding: 100 }}><Spin size="large" /></div>;
  if (!user) return <Navigate to="/login" />;
  if (adminOnly && user.role !== 'ADMIN' && user.role !== 'STAFF') return <Navigate to="/" />;
  return children;
}

import { useSettings } from './context/SettingContext';
import Maintenance from './pages/Maintenance/Maintenance';

import AdminSettings from './pages/admin/Settings/AdminSettings';
import AdminPromotions from './pages/admin/Promotions/AdminPromotions';
import AdminReviews from './pages/admin/Reviews/AdminReviews';
import AdminInventory from './pages/admin/Inventory/AdminInventory';

export default function App() {
  const { user } = useAuth();
  const { settings } = useSettings();

  // If website is OFF and user is not ADMIN, show Maintenance
  if (settings && settings.websiteStatus === false) {
    if (!user || (user.role !== 'ADMIN' && user.role !== 'STAFF')) {
      return (
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="*" element={<Maintenance />} />
        </Routes>
      );
    }
  }

  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route path="/reset-password" element={<ResetPassword />} />
      <Route element={<MainLayout />}>
        <Route path="/" element={<Home />} />
        <Route path="/products" element={<Shop />} />
        <Route path="/product/:slug" element={<ProductDetail />} />
        <Route path="/cart" element={<ProtectedRoute><CartPage /></ProtectedRoute>} />
        <Route path="/checkout" element={<ProtectedRoute><Checkout /></ProtectedRoute>} />
        <Route path="/orders" element={<ProtectedRoute><OrderHistory /></ProtectedRoute>} />
        <Route path="/payment/:orderId" element={<ProtectedRoute><PaymentWaiting /></ProtectedRoute>} />
        <Route path="/profile" element={<ProtectedRoute><Profile /></ProtectedRoute>} />
        <Route path="/wishlist" element={<ProtectedRoute><Wishlist /></ProtectedRoute>} />
      </Route>
      <Route path="/admin" element={<ProtectedRoute adminOnly><AdminLayout /></ProtectedRoute>}>
        <Route index element={<AdminOnly><Dashboard /></AdminOnly>} />
        <Route path="products" element={<AdminProducts />} />
        <Route path="categories" element={<AdminCategories />} />
        <Route path="orders" element={<AdminOrders />} />
        <Route path="users" element={<AdminOnly><AdminUsers /></AdminOnly>} />
        <Route path="settings" element={<AdminOnly><AdminSettings /></AdminOnly>} />
        <Route path="promotions" element={<AdminOnly><AdminPromotions /></AdminOnly>} />
        <Route path="reviews" element={<AdminReviews />} />
        <Route path="inventory" element={<AdminInventory />} />
      </Route>
    </Routes>
  );
}
