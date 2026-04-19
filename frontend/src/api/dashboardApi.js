import API from './axiosClient';

export const getDashboardStats = () => API.get('/dashboard/stats');
export const getUsers = (params) => API.get('/users', { params });
export const toggleUserActive = (id) => API.patch(`/users/${id}/toggle-active`);
