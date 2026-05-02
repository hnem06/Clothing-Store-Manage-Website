import API from './axiosClient';

export const getCategories = () => API.get('/categories');
export const getFlatCategories = () => API.get('/categories/flat');

export const createCategory = (data) => {
  const formData = new FormData();
  formData.append('name', data.name);
  if (data.description) formData.append('description', data.description);
  if (data.parentId) formData.append('parentId', data.parentId);
  if (data.image) formData.append('image', data.image);
  return API.post('/categories', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};

export const updateCategory = (id, data) => {
  const formData = new FormData();
  formData.append('name', data.name);
  if (data.description) formData.append('description', data.description);
  if (data.image) formData.append('image', data.image);
  return API.put(`/categories/${id}`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
};

export const deleteCategory = (id) => API.delete(`/categories/${id}`);
