import API from './axiosClient';

export const getUsers = (params) => API.get('/users', { params });
export const toggleUserActive = (id, lockReason) => API.patch(`/users/${id}/toggle-active`, lockReason ? { lockReason } : {});
