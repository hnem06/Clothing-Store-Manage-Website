import { Input } from 'antd';
import { SearchOutlined } from '@ant-design/icons';

/** Ô tìm kiếm thống nhất cho mọi trang quản trị. */
export default function AdminSearchInput({ value, onChange, placeholder, width = 300 }) {
  return (
    <Input
      prefix={<SearchOutlined style={{ color: '#999' }} />}
      placeholder={placeholder}
      value={value}
      onChange={e => onChange(e.target.value)}
      allowClear
      style={{ width, borderRadius: 8 }}
    />
  );
}
