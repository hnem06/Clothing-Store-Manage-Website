import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button, Input, Form, message, Card } from 'antd';
import { ArrowLeftOutlined } from '@ant-design/icons';
import { forgotPassword } from '../../api/authApi';

export default function ForgotPassword() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [token, setToken] = useState('');

  const handleSubmit = async (values) => {
    setLoading(true);
    try {
      const res = await forgotPassword(values.email);
      setToken(res.data.data);
      setSubmitted(true);
      message.success('Token reset đã được tạo');
    } catch (e) {
      message.error(e.response?.data?.message || 'Lỗi');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="section" style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '80vh' }}>
      <Card style={{ width: 420, borderRadius: 16, boxShadow: '0 4px 20px rgba(0,0,0,0.08)' }}>
        <Button type="link" icon={<ArrowLeftOutlined />} onClick={() => navigate('/login')} style={{ padding: 0, marginBottom: 16 }}>
          Quay lại đăng nhập
        </Button>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, marginBottom: 8 }}>Quên mật khẩu</h1>
        <p style={{ color: '#636E72', marginBottom: 24 }}>Nhập email để nhận token đặt lại mật khẩu</p>

        {!submitted ? (
          <Form onFinish={handleSubmit} layout="vertical">
            <Form.Item name="email" rules={[{ required: true, type: 'email', message: 'Email không hợp lệ' }]}>
              <Input placeholder="Email của bạn" size="large" />
            </Form.Item>
            <Button type="primary" htmlType="submit" block loading={loading} size="large" style={{ borderRadius: 10 }}>
              Gửi yêu cầu
            </Button>
          </Form>
        ) : (
          <div>
            <div style={{ background: '#f8f9fa', padding: 16, borderRadius: 8, marginBottom: 16, wordBreak: 'break-all', fontFamily: 'monospace', fontSize: '0.85rem' }}>
              {token}
            </div>
            <p style={{ color: '#636E72', fontSize: '0.9rem', marginBottom: 16 }}>
              Copy token này và sử dụng để đặt lại mật khẩu. Token có hiệu lực trong 1 giờ.
            </p>
            <Button type="primary" block onClick={() => navigate('/reset-password')} style={{ borderRadius: 10 }}>
              Đặt lại mật khẩu
            </Button>
          </div>
        )}
      </Card>
    </div>
  );
}
