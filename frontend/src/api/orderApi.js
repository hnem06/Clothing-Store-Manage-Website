import API from './axiosClient';

export const placeOrder = (data) => API.post('/orders', data);
export const getMyOrders = () => API.get('/orders/my-orders');
export const getAllOrders = (params) => API.get('/orders', { params });
export const getOrder = (id) => API.get(`/orders/${id}`);
export const updateOrderStatus = (id, status) => API.patch(`/orders/${id}/status`, { status });
export const cancelOrder = (id, cancelReason) => API.patch(`/orders/${id}/cancel`, { cancelReason });
export const changePaymentMethod = (id, method) => API.patch(`/orders/${id}/payment-method`, { method });
export const getBankInfo = (id) => API.get(`/orders/${id}/bank-info`);
