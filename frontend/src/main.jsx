import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { ConfigProvider } from 'antd';
import viVN from 'antd/locale/vi_VN';
import App from './App';
import { AuthProvider } from './context/AuthContext';
import { SettingProvider } from './context/SettingContext';
import './styles/index.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <BrowserRouter>
    <ConfigProvider locale={viVN} theme={{
      token: {
        colorPrimary: '#6C5CE7',
        borderRadius: 10,
        fontFamily: "'Inter', sans-serif",
      }
    }}>
      <AuthProvider>
        <SettingProvider>
          <App />
        </SettingProvider>
      </AuthProvider>
    </ConfigProvider>
  </BrowserRouter>
);
