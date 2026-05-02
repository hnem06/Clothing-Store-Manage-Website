import { createContext, useContext, useState, useEffect } from 'react';
import { getSettings } from '../api/settingApi';
import { Spin } from 'antd';

const SettingContext = createContext(null);

export const SettingProvider = ({ children }) => {
    const [settings, setSettings] = useState(null);
    const [loading, setLoading] = useState(true);

    const refreshSettings = async () => {
        try {
            const res = await getSettings();
            setSettings(res.data.data);
        } catch (error) {
            console.error("Failed to fetch store settings:", error);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        refreshSettings();
    }, []);

    if (loading) {
        return <div style={{ height: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center' }}><Spin size="large" /></div>;
    }

    return (
        <SettingContext.Provider value={{ settings, refreshSettings }}>
            {children}
        </SettingContext.Provider>
    );
};

export const useSettings = () => useContext(SettingContext);
