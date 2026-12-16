import { useState, useEffect, useRef } from 'react';
import { Table, Tag, Button, Avatar, message, Input, Space, Tooltip, Modal, Select } from 'antd';
import { UserOutlined, LockOutlined, UnlockOutlined } from '@ant-design/icons';
import { getUsers, toggleUserActive } from '../../../api/userApi';
import { useAdminSearch } from '../../../utils/adminSearch';
import AdminSearchInput from '../../../components/admin/AdminSearchInput';

const roleColor = { ADMIN: 'red', STAFF: 'blue', CUSTOMER: 'green' };
const roleLabel = { ADMIN: '🛡️ Admin', STAFF: '👔 Nhân viên', CUSTOMER: 'Khách hàng' };

export default function AdminUsers() {
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const { text, setText, keyword } = useAdminSearch();
  const [role, setRole] = useState(undefined);
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const [lockModal, setLockModal] = useState({ open: false, userId: null, userName: '' });
  const [lockReason, setLockReason] = useState('');
  const [locking, setLocking] = useState(false);

  const reqId = useRef(0);  // chỉ nhận kết quả của lần tìm mới nhất (tránh kết quả cũ về sau đè lên)
  const fetchUsers = async (p = 0) => {
    const id = ++reqId.current;
    setLoading(true);
    try {
      // Tìm phía server → tìm được trên TOÀN BỘ người dùng, không chỉ trang đang xem
      const res = await getUsers({ page: p, size: 15, keyword: keyword || undefined, role });
      if (id !== reqId.current) return;
      setUsers(res.data.data.content);
      setTotal(res.data.data.totalElements);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { setPage(0); }, [keyword, role]);
  useEffect(() => { fetchUsers(page); }, [page, keyword, role]);

  const handleToggle = async (id, currentActive, userName) => {
    if (currentActive) {
      // Khóa → cần lý do
      setLockReason('');
      setLockModal({ open: true, userId: id, userName });
    } else {
      // Mở khóa → không cần lý do
      try {
        await toggleUserActive(id, null);
        message.success('Đã kích hoạt tài khoản');
        fetchUsers(page);
      } catch {
        message.error('Có lỗi xảy ra');
      }
    }
  };

  const handleConfirmLock = async () => {
    if (!lockReason.trim()) {
      message.warning('Vui lòng nhập lý do khóa tài khoản');
      return;
    }
    setLocking(true);
    try {
      await toggleUserActive(lockModal.userId, lockReason.trim());
      message.success('Đã khóa tài khoản');
      setLockModal({ open: false, userId: null, userName: '' });
      fetchUsers(page);
    } catch {
      message.error('Có lỗi xảy ra');
    } finally {
      setLocking(false);
    }
  };


  const columns = [
    {
      title: 'Người dùng', key: 'user',
      render: (_, r) => (
        <Space>
          <Avatar icon={<UserOutlined />} style={{ background: roleColor[r.role] === 'red' ? '#FF7675' : roleColor[r.role] === 'blue' ? '#74B9FF' : '#55EFC4' }} />
          <div>
            <div style={{ fontWeight: 600 }}>{r.fullName}</div>
            <div style={{ fontSize: '0.8rem', color: '#636E72' }}>{r.email}</div>
          </div>
        </Space>
      )
    },
    { title: 'Số điện thoại', dataIndex: 'phone', render: v => v || <span style={{ color: '#ccc' }}>Chưa có</span> },
    {
      title: 'Vai trò', dataIndex: 'role',
      render: v => <Tag color={roleColor[v]}>{roleLabel[v] || v}</Tag>
    },
    {
      title: 'Trạng thái', dataIndex: 'isActive',
      render: v => v
        ? <Tag color="green">✅ Đang hoạt động</Tag>
        : <Tag color="red">🔒 Đã khóa</Tag>
    },
    {
      title: 'Hành động', key: 'actions',
      render: (_, r) => (
        <Space>
          <Tooltip title={r.isActive ? 'Khóa tài khoản' : 'Mở khóa tài khoản'}>
            <Button
              size="small"
              type={r.isActive ? 'default' : 'primary'}
              danger={r.isActive}
              icon={r.isActive ? <LockOutlined /> : <UnlockOutlined />}
              onClick={() => handleToggle(r.id, r.isActive, r.fullName)}
            >
              {r.isActive ? 'Khóa' : 'Kích hoạt'}
            </Button>
          </Tooltip>
          {r.lockReason && !r.isActive && (
            <Tooltip title={`Lý do: ${r.lockReason}`}>
              <Tag color="orange" style={{ cursor: 'help' }}>Xem lý do</Tag>
            </Tooltip>
          )}
        </Space>
      )
    }
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, margin: 0, whiteSpace: 'nowrap' }}>Quản Lý Người Dùng</h1>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
          <AdminSearchInput value={text} onChange={setText} placeholder="Tìm theo tên, email, SĐT..." />
          <Select placeholder="Vai trò" value={role} onChange={setRole} allowClear style={{ width: 160 }}
            options={Object.entries(roleLabel).map(([value, label]) => ({ value, label }))} />
        </div>
      </div>

      <Table
        columns={columns}
        dataSource={users}
        rowKey="id"
        loading={loading}
        style={{ background: 'white', borderRadius: 12 }}
        pagination={{
          current: page + 1,
          total,
          pageSize: 15,
          onChange: p => setPage(p - 1),
          showTotal: (t) => `Tổng ${t} người dùng`
        }}
        locale={{ emptyText: keyword ? `Không có người dùng nào khớp “${keyword}”` : 'Chưa có người dùng' }}
      />

      <Modal
        title={`🔒 Khóa tài khoản: ${lockModal.userName}`}
        open={lockModal.open}
        onCancel={() => setLockModal({ open: false, userId: null, userName: '' })}
        onOk={handleConfirmLock}
        okText="Xác nhận khóa"
        cancelText="Hủy"
        okButtonProps={{ danger: true, loading: locking }}
      >
        <p style={{ marginBottom: 12, color: '#636E72' }}>
          Tài khoản sẽ bị khóa và người dùng không thể đăng nhập. Vui lòng nhập lý do:
        </p>
        <Input.TextArea
          rows={3}
          placeholder="VD: Vi phạm điều khoản sử dụng, spam, lừa đảo..."
          value={lockReason}
          onChange={e => setLockReason(e.target.value)}
          maxLength={200}
          showCount
          autoFocus
        />
      </Modal>
    </div>
  );
}
