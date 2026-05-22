import { Result, Button } from 'antd';
import { SettingOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';

export default function Maintenance() {
    const navigate = useNavigate();
    return (
        <div style={{ height: '100vh', display: 'flex', justifyContent: 'center', alignItems: 'center', background: '#f5f5f5' }}>
            <Result
                icon={<SettingOutlined style={{ color: '#000000' }} />}
                title="Hệ Thống Đang Bảo Trì"
                subTitle="Xin lỗi vì sự bất tiện này. Chúng tôi đang nâng cấp hệ thống và sẽ quay lại sớm nhất."
                extra={
                    <Button type="text" onClick={() => navigate('/login')}>
                        Đăng nhập Quản trị viên
                    </Button>
                }
            />
        </div>
    );
}
