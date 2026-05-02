import { useState, useEffect } from 'react';
import { Form, Input, Button, Switch, Card, message, Spin, Row, Col, Typography, Divider } from 'antd';
import { GlobalOutlined, PhoneOutlined, MailOutlined, HomeOutlined, FacebookOutlined, InstagramOutlined, SaveOutlined } from '@ant-design/icons';
import { useSettings } from '../../../context/SettingContext';
import { updateSettings } from '../../../api/settingApi';

const { Title, Text } = Typography;

export default function AdminSettings() {
    const { settings, refreshSettings } = useSettings();
    const [form] = Form.useForm();
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        if (settings) {
            form.setFieldsValue(settings);
        }
    }, [settings, form]);

    const handleSave = async (values) => {
        setLoading(true);
        try {
            await updateSettings(values);
            message.success('Cập nhật cấu hình website thành công');
            refreshSettings();
        } catch (error) {
            message.error('Lỗi khi cập nhật cấu hình');
        } finally {
            setLoading(false);
        }
    };

    if (!settings) {
        return <div style={{ textAlign: 'center', padding: 50 }}><Spin /></div>;
    }

    return (
        <div style={{ maxWidth: 800, margin: '0 auto' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
                <Title level={2} style={{ margin: 0 }}>Cấu Hình Website</Title>
            </div>

            <Card style={{ borderRadius: 12, boxShadow: '0 2px 8px rgba(0,0,0,0.05)' }}>
                <Form
                    form={form}
                    layout="vertical"
                    onFinish={handleSave}
                    initialValues={{ websiteStatus: true }}
                >
                    <Divider orientation="left"><GlobalOutlined /> Trạng thái hoạt động</Divider>
                    <Form.Item name="websiteStatus" valuePropName="checked">
                        <Switch checkedChildren="Website Đang Mở" unCheckedChildren="Chế độ Bảo Trì (Đóng)" />
                    </Form.Item>
                    <Text type="secondary" style={{ display: 'block', marginBottom: 24 }}>
                        Nếu tắt, người dùng truy cập trang chủ sẽ thấy thông báo bảo trì. Chỉ Admin mới có thể truy cập trang quản trị.
                    </Text>

                    <Divider orientation="left"><HomeOutlined /> Thông tin liên hệ</Divider>
                    <Row gutter={16}>
                        <Col span={24}>
                            <Form.Item label="Địa chỉ cửa hàng" name="address" rules={[{ required: true }]}>
                                <Input prefix={<HomeOutlined />} placeholder="VD: 123 Nguyễn Huệ, Q.1, TP.HCM" />
                            </Form.Item>
                        </Col>
                        <Col span={12}>
                            <Form.Item label="Hotline" name="hotline" rules={[{ required: true }]}>
                                <Input prefix={<PhoneOutlined />} placeholder="VD: 0901 234 567" />
                            </Form.Item>
                        </Col>
                        <Col span={12}>
                            <Form.Item label="Email hỗ trợ" name="email" rules={[{ required: true, type: 'email' }]}>
                                <Input prefix={<MailOutlined />} placeholder="VD: info@fashion.vn" />
                            </Form.Item>
                        </Col>
                    </Row>

                    <Divider orientation="left"><FacebookOutlined /> Mạng xã hội & Khác</Divider>
                    <Row gutter={16}>
                        <Col span={24}>
                            <Form.Item label="Link Facebook" name="facebookLink">
                                <Input prefix={<FacebookOutlined style={{ color: '#1877f2' }} />} placeholder="https://facebook.com/..." />
                            </Form.Item>
                        </Col>
                        <Col span={12}>
                            <Form.Item label="Link Instagram" name="instagramLink">
                                <Input prefix={<InstagramOutlined style={{ color: '#e1306c' }} />} placeholder="https://instagram.com/..." />
                            </Form.Item>
                        </Col>
                        <Col span={12}>
                            <Form.Item label="Link Tiktok" name="tiktokLink">
                                <Input placeholder="https://tiktok.com/@..." />
                            </Form.Item>
                        </Col>
                        <Col span={24}>
                            <Form.Item label="Dòng chữ bản quyền (Footer)" name="copyrightText">
                                <Input placeholder="VD: © 2026 FASHION Store. All rights reserved." />
                            </Form.Item>
                        </Col>
                    </Row>

                    <div style={{ marginTop: 24, textAlign: 'right' }}>
                        <Button type="primary" htmlType="submit" icon={<SaveOutlined />} loading={loading} size="large" style={{ borderRadius: 8 }}>
                            Lưu cấu hình
                        </Button>
                    </div>
                </Form>
            </Card>
        </div>
    );
}
