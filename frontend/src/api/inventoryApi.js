import API from './axiosClient';

export const getInventoryLogs = (page = 0, size = 20) =>
  API.get(`/inventory/logs?page=${page}&size=${size}`);
export const getLowStock = (threshold = 10) =>
  API.get(`/inventory/low-stock?threshold=${threshold}`);
export const createInventoryLog = (data) =>
  API.post('/inventory/logs', data);
