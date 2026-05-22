import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { ConfigProvider } from 'antd';
import viVN from 'antd/locale/vi_VN';
import App from './App';
import { AuthProvider } from './context/AuthContext';
import { SettingProvider } from './context/SettingContext';
import { CartProvider } from './context/CartContext';
import './styles/index.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <BrowserRouter>
    <ConfigProvider locale={viVN} theme={{
      token: {
        colorPrimary: '#000000',
        borderRadius: 16,
        colorBgBase: '#F5F5F0',
        colorBgContainer: '#ffffff',
        fontFamily: "'Inter', sans-serif",
      },
      components: {
        Menu: {
          itemSelectedColor: '#ffffff',
          itemSelectedBg: '#000000',
        },
      },
    }}>
      <AuthProvider>
        <CartProvider>
          <SettingProvider>
            <App />
          </SettingProvider>
        </CartProvider>
      </AuthProvider>
    </ConfigProvider>
  </BrowserRouter>
);
