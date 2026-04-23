import API from './axiosClient';

export const getProducts = (params) => API.get('/products', { params });
export const getProductBySlug = (slug) => API.get(`/products/slug/${slug}`);
export const getProductById = (id) => API.get(`/products/${id}`);
export const getFeaturedProducts = () => API.get('/products/featured');
export const getRelatedProducts = (id) => API.get(`/products/${id}/related`);
export const createProduct = (data) => API.post('/products', data);
export const updateProduct = (id, data) => API.put(`/products/${id}`, data);
export const deleteProduct = (id) => API.delete(`/products/${id}`);

export const uploadProductImages = (files) => {
  const formData = new FormData();
  files.forEach(file => formData.append('files', file));
  return API.post('/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};

