import API from './axiosClient';

export const getCart = () => API.get('/cart');
export const addToCart = (data) => API.post('/cart/items', data);
export const updateCartItem = (id, quantity) => API.put(`/cart/items/${id}`, { quantity });
export const removeCartItem = (id) => API.delete(`/cart/items/${id}`);
export const clearCart = () => API.delete('/cart/clear');
