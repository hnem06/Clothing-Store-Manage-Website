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
    PENDING: 'gold', CONFIRMED: 'blue', PROCESSING: 'cyan',
    SHIPPING: 'purple', DELIVERED: 'green', CANCELLED: 'red', RETURNED: 'volcano'
  };
  return map[status] || 'default';
};

export const getStatusText = (status) => {
  const map = {
    PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', PROCESSING: 'Đang xử lý',
    SHIPPING: 'Đang giao', DELIVERED: 'Đã giao', CANCELLED: 'Đã hủy', RETURNED: 'Đã trả'
  };
  return map[status] || status;
};
