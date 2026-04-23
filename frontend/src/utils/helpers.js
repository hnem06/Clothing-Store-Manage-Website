// Backend base URL (without /api) - đọc từ biến môi trường
export const API_BASE = import.meta.env.VITE_BACKEND_URL || 'http://localhost:8080';

export const getImageUrl = (url) => {
  if (!url) return '';
  // Already a full URL
  if (url.startsWith('http://') || url.startsWith('https://')) return url;
  // Relative path from backend (e.g. /uploads/xxx.jpg)
  return API_BASE + url;
};

export const formatVND = (amount) => {
  if (amount == null) return '0₫';
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount);
};

export const formatSize = (size) => {
  if (!size) return '';
  return size.replace('SIZE_', '');
};

export const getStatusColor = (status) => {
  const map = {
    PENDING_PAYMENT: 'orange', PENDING: 'gold', CONFIRMED: 'blue', PROCESSING: 'cyan',
    SHIPPING: 'purple', DELIVERED: 'green', CANCELLED: 'red', RETURNED: 'volcano'
  };
  return map[status] || 'default';
};

export const getStatusText = (status) => {
  const map = {
    PENDING_PAYMENT: 'Chờ thanh toán', PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', PROCESSING: 'Đang xử lý',
    SHIPPING: 'Đang giao', DELIVERED: 'Đã giao', CANCELLED: 'Đã hủy', RETURNED: 'Đã trả'
  };
  return map[status] || status;
};

export const getPaymentMethodText = (method) => {
  const map = { COD: 'Khi nhận hàng', BANK_TRANSFER: 'Chuyển khoản', MOMO: 'MoMo', VNPAY: 'VNPay' };
  return map[method] || method;
};

export const getPaymentStatusText = (status) => {
  const map = { PENDING: 'Chưa thanh toán', COMPLETED: 'Đã thanh toán', FAILED: 'Thất bại', REFUNDED: 'Đã hoàn tiền' };
  return map[status] || status;
};
