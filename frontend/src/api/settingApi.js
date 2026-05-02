import axiosClient from './axiosClient';

export const getSettings = () => {
    return axiosClient.get('/settings/public');
};

export const updateSettings = (data) => {
    return axiosClient.put('/settings', data);
};
