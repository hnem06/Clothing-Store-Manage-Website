import API from './axiosClient';

export const getMyAddresses = () => API.get('/addresses');
export const createAddress = (data) => API.post('/addresses', data);
export const setDefaultAddress = (id) => API.patch(`/addresses/${id}/set-default`);
export const deleteAddress = (id) => API.delete(`/addresses/${id}`);
