import API from './axiosClient';

export const getCategories = () => API.get('/categories');
export const getFlatCategories = () => API.get('/categories/flat');
export const createCategory = (data) => API.post('/categories', data);
export const updateCategory = (id, data) => API.put(`/categories/${id}`, data);
export const deleteCategory = (id) => API.delete(`/categories/${id}`);
