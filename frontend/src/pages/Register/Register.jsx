import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Form, Input, Button, message } from 'antd';
import { MailOutlined, LockOutlined, UserOutlined, PhoneOutlined } from '@ant-design/icons';
import { register } from '../../api/authApi';
import { useAuth } from '../../context/AuthContext';

export default function Register() {
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const { loginUser } = useAuth();

  const onFinish = async (values) => {
    setLoading(true);
    try {
      const res = await register(values);
      const { accessToken, user } = res.data.data;
      loginUser(accessToken, user);
      message.success('Đăng ký thành công!');
      navigate('/');
    } catch (e) { message.error(e.response?.data?.message || 'Đăng ký thất bại'); }
    finally { setLoading(false); }
  };

  return (
    <div className="auth-container">
      <div className="auth-card">
        <h2>Đăng Ký</h2>
        <p className="subtitle">Tạo tài khoản mới 🚀</p>
        <Form onFinish={onFinish} size="large" layout="vertical">
          <Form.Item name="fullName" rules={[{ required: true, message: 'Nhập họ tên' }]}>
            <Input prefix={<UserOutlined />} placeholder="Họ và tên" style={{ borderRadius: 10, height: 48 }} />
          </Form.Item>
          <Form.Item name="email" rules={[{ required: true, type: 'email', message: 'Email không hợp lệ' }]}>
            <Input prefix={<MailOutlined />} placeholder="Email" style={{ borderRadius: 10, height: 48 }} />
          </Form.Item>
          <Form.Item name="phone">
            <Input prefix={<PhoneOutlined />} placeholder="Số điện thoại" style={{ borderRadius: 10, height: 48 }} />
          </Form.Item>
          <Form.Item name="password" rules={[{ required: true, min: 6, message: 'Mật khẩu tối thiểu 6 ký tự' }]}>
            <Input.Password prefix={<LockOutlined />} placeholder="Mật khẩu" style={{ borderRadius: 10, height: 48 }} />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading}
            style={{ height: 50, borderRadius: 12, fontWeight: 600, fontSize: '1rem', marginTop: 8 }}>
            Đăng ký
          </Button>
        </Form>
        <div style={{ textAlign: 'center', marginTop: 24, color: '#636E72' }}>
          Đã có tài khoản? <Link to="/login" style={{ color: '#000000', fontWeight: 600 }}>Đăng nhập</Link>
        </div>
      </div>
    </div>
  );
}
