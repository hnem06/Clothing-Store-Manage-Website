import API from './axiosClient';

export const getPromotions = () => API.get('/promotions');
export const getPromotionById = (id) => API.get(`/promotions/${id}`);
export const createPromotion = (data) => API.post('/promotions', data);
export const updatePromotion = (id, data) => API.put(`/promotions/${id}`, data);
export const deletePromotion = (id) => API.delete(`/promotions/${id}`);
export const validatePromotion = (code, subtotal) => API.post('/promotions/validate', { code, subtotal });
