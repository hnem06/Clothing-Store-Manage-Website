import API from './axiosClient';

export const getInventoryLogs = (params = {}) =>
  API.get('/inventory/logs', { params: { page: 0, size: 20, ...params } });
export const getLowStock = (threshold = 10) =>
  API.get(`/inventory/low-stock?threshold=${threshold}`);
export const createInventoryLog = (data) =>
  API.post('/inventory/logs', data);
