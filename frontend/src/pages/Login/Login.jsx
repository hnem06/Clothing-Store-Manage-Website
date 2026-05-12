import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Form, Input, Button, message } from 'antd';
import { MailOutlined, LockOutlined } from '@ant-design/icons';
import { login } from '../../api/authApi';
import { useAuth } from '../../context/AuthContext';

export default function Login() {
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const { loginUser } = useAuth();

  const onFinish = async (values) => {
    setLoading(true);
    try {
      const res = await login(values);
      const { accessToken, user } = res.data.data;
      loginUser(accessToken, user);
      message.success('Đăng nhập thành công!');
      navigate('/');
    } catch (e) { message.error(e.response?.data?.message || 'Đăng nhập thất bại'); }
    finally { setLoading(false); }
  };

  return (
    <div className="auth-container">
      <div className="auth-card">
        <h2>Đăng Nhập</h2>
        <p className="subtitle">Chào mừng trở lại ✨</p>
        <Form onFinish={onFinish} size="large" layout="vertical">
          <Form.Item name="email" rules={[{ required: true, type: 'email', message: 'Email không hợp lệ' }]}>
            <Input prefix={<MailOutlined />} placeholder="Email" style={{ borderRadius: 10, height: 48 }} />
          </Form.Item>
          <Form.Item name="password" rules={[{ required: true, message: 'Nhập mật khẩu' }]}>
            <Input.Password prefix={<LockOutlined />} placeholder="Mật khẩu" style={{ borderRadius: 10, height: 48 }} />
          </Form.Item>
          <div style={{ textAlign: 'right', marginBottom: 8 }}>
            <Link to="/forgot-password" style={{ color: '#6C5CE7', fontSize: '0.9rem' }}>Quên mật khẩu?</Link>
          </div>
          <Button type="primary" htmlType="submit" block loading={loading}
            style={{ height: 50, borderRadius: 12, fontWeight: 600, fontSize: '1rem', marginTop: 8 }}>
            Đăng nhập
          </Button>
        </Form>
        <div style={{ textAlign: 'center', marginTop: 24, color: '#636E72' }}>
          Chưa có tài khoản? <Link to="/register" style={{ color: '#6C5CE7', fontWeight: 600 }}>Đăng ký ngay</Link>
        </div>
        <div style={{ marginTop: 20, padding: 16, background: '#f8f9fa', borderRadius: 10, fontSize: '0.8rem', color: '#636E72' }}>
          <strong>Demo accounts:</strong><br/>
          Admin: admin@cuahang.com / admin123<br/>
          Customer: customer@gmail.com / customer123
        </div>
      </div>
    </div>
  );
}
