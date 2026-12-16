import API from './axiosClient';

export const getProductReviews = (productId, page = 0, size = 10) =>
  API.get(`/reviews/product/${productId}?page=${page}&size=${size}`);
export const getAllReviews = (params = {}) =>
  API.get('/reviews/admin/all', { params: { page: 0, size: 20, ...params } });
export const createReview = (productId, data) =>
  API.post(`/reviews/product/${productId}`, data);
export const canReview = (productId) =>
  API.get(`/reviews/product/${productId}/can-review`);
export const updateReview = (id, data) =>
  API.put(`/reviews/${id}`, data);
export const deleteReview = (id) =>
  API.delete(`/reviews/${id}`);
export const approveReview = (id) =>
  API.patch(`/reviews/${id}/approve`);
export const rejectReview = (id) =>
  API.patch(`/reviews/${id}/reject`);
