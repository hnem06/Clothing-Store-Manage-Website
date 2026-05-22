import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button, Input, Form, message, Card } from 'antd';
import { ArrowLeftOutlined } from '@ant-design/icons';
import { resetPassword } from '../../api/authApi';

export default function ResetPassword() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (values) => {
    setLoading(true);
    try {
      await resetPassword({ token: values.token, newPassword: values.newPassword });
      message.success('Đặt lại mật khẩu thành công! Vui lòng đăng nhập');
      navigate('/login');
    } catch (e) {
      message.error(e.response?.data?.message || 'Token không hợp lệ hoặc đã hết hạn');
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
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, marginBottom: 8 }}>Đặt lại mật khẩu</h1>
        <p style={{ color: '#636E72', marginBottom: 24 }}>Nhập token và mật khẩu mới</p>

        <Form onFinish={handleSubmit} layout="vertical">
          <Form.Item name="token" rules={[{ required: true, message: 'Nhập token' }]}>
            <Input placeholder="Token reset" size="large" />
          </Form.Item>
          <Form.Item name="newPassword" rules={[{ required: true, min: 6, message: 'Mật khẩu tối thiểu 6 ký tự' }]}>
            <Input.Password placeholder="Mật khẩu mới" size="large" />
          </Form.Item>
          <Form.Item
            name="confirmPassword"
            rules={[
              { required: true },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('newPassword') === value) {
                    return Promise.resolve();
                  }
                  return Promise.reject(new Error('Mật khẩu xác nhận không khớp'));
                },
              }),
            ]}
          >
            <Input.Password placeholder="Xác nhận mật khẩu" size="large" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading} size="large" style={{ borderRadius: 10 }}>
            Đặt lại mật khẩu
          </Button>
        </Form>
      </Card>
    </div>
  );
}
