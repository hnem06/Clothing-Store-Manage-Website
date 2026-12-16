import { useState, useEffect, useRef } from 'react';
import { Table, Button, Tag, Space, message, Modal, Rate, Select } from 'antd';
import { CheckOutlined, CloseOutlined, DeleteOutlined } from '@ant-design/icons';
import { getAllReviews, approveReview, rejectReview, deleteReview } from '../../../api/reviewApi';
import dayjs from 'dayjs';
import { useAdminSearch } from '../../../utils/adminSearch';
import AdminSearchInput from '../../../components/admin/AdminSearchInput';

export default function AdminReviews() {
  const [reviews, setReviews] = useState([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const { text, setText, keyword } = useAdminSearch();
  const [approved, setApproved] = useState(undefined);

  const reqId = useRef(0);  // chỉ nhận kết quả của lần tìm mới nhất
  const fetchReviews = () => {
    const id = ++reqId.current;
    setLoading(true);
    getAllReviews({ page, size: 20, keyword: keyword || undefined, approved })
      .then(r => {
        if (id !== reqId.current) return;
        const data = r.data.data;
        setReviews(data.content || []);
        setTotal(data.totalElements || 0);
      })
      .catch(() => message.error('Không thể tải danh sách đánh giá'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { setPage(0); }, [keyword, approved]);
  useEffect(() => { fetchReviews(); }, [page, keyword, approved]);

  const handleApprove = async (id) => {
    try { await approveReview(id); message.success('Đã phê duyệt'); fetchReviews(); }
    catch (e) { message.error('Lỗi'); }
  };

  const handleReject = async (id) => {
    try { await rejectReview(id); message.success('Đã từ chối'); fetchReviews(); }
    catch (e) { message.error('Lỗi'); }
  };

  const handleDelete = (id) => {
    Modal.confirm({
      title: 'Xác nhận xóa?',
      content: 'Đánh giá sẽ bị xóa vĩnh viễn',
      onOk: async () => {
        try { await deleteReview(id); message.success('Đã xóa'); fetchReviews(); }
        catch (e) { message.error('Lỗi xóa'); }
      }
    });
  };

  const columns = [
    {
      title: 'Sản phẩm',
      dataIndex: 'productName',
      render: (t, r) => <div><div style={{ fontWeight: 600 }}>{t}</div><div style={{ fontSize: '0.8rem', color: '#888' }}>ID: {r.productId}</div></div>
    },
    {
      title: 'Khách hàng',
      render: (_, r) => <div><div>{r.userName}</div><div style={{ fontSize: '0.8rem', color: '#888' }}>{r.userEmail}</div></div>
    },
    {
      title: 'Đánh giá',
      render: (_, r) => (
        <div>
          <Rate disabled defaultValue={r.rating} style={{ fontSize: 14 }} />
          <div style={{ color: '#636E72', marginTop: 4, maxWidth: 300 }}>{r.comment}</div>
        </div>
      )
    },
    {
      title: 'Trạng thái',
      dataIndex: 'isApproved',
      render: (v) => v ? <Tag color="green">Đã duyệt</Tag> : <Tag color="orange">Chờ duyệt</Tag>
    },
    {
      title: 'Ngày tạo',
      dataIndex: 'createdAt',
      render: (v) => dayjs(v).format('DD/MM/YYYY HH:mm')
    },
    {
      title: '',
      key: 'actions',
      width: 180,
      render: (_, r) => (
        <Space>
          {!r.isApproved && (
            <Button type="text" icon={<CheckOutlined />} style={{ color: '#00B894' }} onClick={() => handleApprove(r.id)}>
              Duyệt
            </Button>
          )}
          {r.isApproved && (
            <Button type="text" icon={<CloseOutlined />} style={{ color: '#e17055' }} onClick={() => handleReject(r.id)}>
              Ẩn
            </Button>
          )}
          <Button type="text" danger icon={<DeleteOutlined />} onClick={() => handleDelete(r.id)} />
        </Space>
      )
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, margin: 0, whiteSpace: 'nowrap' }}>Quản Lý Đánh Giá</h1>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <AdminSearchInput value={text} onChange={setText} placeholder="Tên sản phẩm, khách hàng, nội dung..." />
          <Select placeholder="Trạng thái" value={approved} onChange={setApproved} allowClear style={{ width: 150 }}
            options={[{ value: false, label: 'Chờ duyệt' }, { value: true, label: 'Đã duyệt' }]} />
        </div>
      </div>
      <Table
        columns={columns}
        dataSource={reviews}
        rowKey="id"
        loading={loading}
        pagination={{ current: page + 1, total, pageSize: 20, onChange: p => setPage(p - 1), showTotal: t => `${t} đánh giá` }}
        locale={{ emptyText: keyword ? `Không có đánh giá nào khớp “${keyword}”` : 'Chưa có đánh giá' }}
        style={{ background: 'white', borderRadius: 12 }}
      />
    </div>
  );
}
