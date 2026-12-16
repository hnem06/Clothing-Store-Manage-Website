import { useState, useEffect } from 'react';
import { Table, Button, Tag, Space, message, Modal, Form, Input, InputNumber, DatePicker, Select, Switch } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { getPromotions, createPromotion, updatePromotion, deletePromotion } from '../../../api/promotionApi';
import { formatVND } from '../../../utils/helpers';
import dayjs from 'dayjs';
import { useAdminSearch, matchesKeyword } from '../../../utils/adminSearch';
import AdminSearchInput from '../../../components/admin/AdminSearchInput';

/** Trạng thái hiển thị của một mã tại thời điểm hiện tại. */
const promoStatus = (r) => {
  const now = dayjs();
  if (!r.isActive) return 'OFF';
  if (now.isAfter(dayjs(r.endDate))) return 'EXPIRED';
  if (now.isBefore(dayjs(r.startDate))) return 'UPCOMING';
  if (r.usageLimit && r.usedCount >= r.usageLimit) return 'USED_UP';
  return 'RUNNING';
};
const PROMO_STATUS = {
  RUNNING: { label: 'Đang hoạt động', color: 'green' },
  UPCOMING: { label: 'Chưa bắt đầu', color: 'blue' },
  USED_UP: { label: 'Hết lượt dùng', color: 'purple' },
  EXPIRED: { label: 'Đã hết hạn', color: 'orange' },
  OFF: { label: 'Đã tắt', color: 'red' },
};

const { RangePicker } = DatePicker;

export default function AdminPromotions() {
  const [promotions, setPromotions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form] = Form.useForm();
  const { text, setText, keyword } = useAdminSearch(200);
  const [status, setStatus] = useState(undefined);

  const fetchPromotions = () => {
    setLoading(true);
    getPromotions()
      .then(r => setPromotions(r.data.data || []))
      .catch(() => message.error('Không thể tải danh sách khuyến mãi'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { fetchPromotions(); }, []);

  const openCreateModal = () => {
    setEditingId(null);
    form.resetFields();
    form.setFieldsValue({
      discountType: 'PERCENTAGE',
      isActive: true,
      minOrderAmount: 0,
    });
    setModalOpen(true);
  };

  const openEditModal = (record) => {
    setEditingId(record.id);
    form.setFieldsValue({
      code: record.code,
      name: record.name,
      description: record.description,
      discountType: record.discountType,
      discountValue: record.discountValue,
      minOrderAmount: record.minOrderAmount || 0,
      maxDiscount: record.maxDiscount,
      usageLimit: record.usageLimit,
      isActive: record.isActive,
      dateRange: [dayjs(record.startDate), dayjs(record.endDate)],
    });
    setModalOpen(true);
  };

  const handleSubmit = async (values) => {
    setSubmitting(true);
    try {
      const payload = {
        code: values.code,
        name: values.name,
        description: values.description,
        discountType: values.discountType,
        discountValue: values.discountValue,
        minOrderAmount: values.minOrderAmount || 0,
        maxDiscount: values.maxDiscount,
        usageLimit: values.usageLimit,
        startDate: values.dateRange[0].format('YYYY-MM-DDTHH:mm:ss'),
        endDate: values.dateRange[1].format('YYYY-MM-DDTHH:mm:ss'),
        isActive: values.isActive,
        productIds: [],
      };

      if (editingId) {
        await updatePromotion(editingId, payload);
        message.success('Cập nhật khuyến mãi thành công');
      } else {
        await createPromotion(payload);
        message.success('Tạo khuyến mãi thành công');
      }
      setModalOpen(false);
      form.resetFields();
      fetchPromotions();
    } catch (e) {
      message.error(e.response?.data?.message || 'Lỗi');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = (id) => {
    Modal.confirm({
      title: 'Xác nhận xóa?',
      content: 'Mã khuyến mãi sẽ bị vô hiệu hóa',
      onOk: async () => {
        try { await deletePromotion(id); message.success('Đã xóa'); fetchPromotions(); }
        catch (e) { message.error('Lỗi xóa'); }
      }
    });
  };

  const columns = [
    { title: 'Mã', dataIndex: 'code', render: (t) => <Tag color="blue" style={{ fontFamily: 'monospace', fontSize: '0.9rem' }}>{t}</Tag> },
    { title: 'Tên', dataIndex: 'name', render: (t, r) => <div><div style={{ fontWeight: 600 }}>{t}</div><div style={{ fontSize: '0.8rem', color: '#888' }}>{r.description}</div></div> },
    { title: 'Giảm giá', dataIndex: 'discountType', render: (t, r) => (
      <span>
        {t === 'PERCENTAGE' ? `${r.discountValue}%` : formatVND(r.discountValue)}
        {r.maxDiscount && <div style={{ fontSize: '0.75rem', color: '#888' }}>Tối đa {formatVND(r.maxDiscount)}</div>}
      </span>
    )},
    { title: 'Đơn tối thiểu', dataIndex: 'minOrderAmount', render: (v) => formatVND(v || 0) },
    { title: 'Lượt dùng', dataIndex: 'usedCount', render: (v, r) => (
      <span>{v}{r.usageLimit ? ` / ${r.usageLimit}` : ''}</span>
    )},
    {
      title: 'Thờ gian', render: (_, r) => (
        <div style={{ fontSize: '0.8rem' }}>
          <div>{dayjs(r.startDate).format('DD/MM/YYYY HH:mm')}</div>
          <div>{dayjs(r.endDate).format('DD/MM/YYYY HH:mm')}</div>
        </div>
      )
    },
    {
      title: 'Trạng thái', dataIndex: 'isActive', render: (_, r) => {
        const s = PROMO_STATUS[promoStatus(r)];
        return <Tag color={s.color}>{s.label}</Tag>;
      }
    },
    {
      title: '', key: 'actions', width: 120, render: (_, r) => (
        <Space>
          <Button type="text" icon={<EditOutlined />} style={{ color: '#000000' }} onClick={() => openEditModal(r)} />
          <Button type="text" danger icon={<DeleteOutlined />} onClick={() => handleDelete(r.id)} />
        </Space>
      )
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, margin: 0, whiteSpace: 'nowrap' }}>Quản Lý Khuyến Mãi</h1>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <AdminSearchInput value={text} onChange={setText} placeholder="Mã hoặc tên khuyến mãi..." />
          <Select placeholder="Trạng thái" value={status} onChange={setStatus} allowClear style={{ width: 170 }}
            options={Object.entries(PROMO_STATUS).map(([value, v]) => ({ value, label: v.label }))} />
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreateModal} style={{ borderRadius: 8 }}>
            Thêm khuyến mãi
          </Button>
        </div>
      </div>

      <Table columns={columns} rowKey="id" loading={loading}
        dataSource={promotions.filter(p => matchesKeyword(keyword, p.code, p.name, p.description)
          && (!status || promoStatus(p) === status))}
        locale={{ emptyText: keyword || status ? 'Không có mã nào khớp bộ lọc' : 'Chưa có khuyến mãi' }}
        style={{ background: 'white', borderRadius: 12 }} />

      <Modal
        title={editingId ? 'Chỉnh sửa khuyến mãi' : 'Thêm khuyến mãi mới'}
        open={modalOpen}
        onCancel={() => { setModalOpen(false); form.resetFields(); }}
        footer={null}
        width={600}
      >
        <Form form={form} onFinish={handleSubmit} layout="vertical" style={{ marginTop: 16 }}>
          <Form.Item name="code" label="Mã khuyến mãi" rules={[{ required: true, message: 'Nhập mã khuyến mãi' }]}>
            <Input placeholder="VD: SALE20" style={{ textTransform: 'uppercase' }} />
          </Form.Item>
          <Form.Item name="name" label="Tên khuyến mãi" rules={[{ required: true }]}>
            <Input placeholder="VD: Giảm 20% toàn bộ sản phẩm" />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Space style={{ width: '100%' }}>
            <Form.Item name="discountType" label="Loại giảm giá" rules={[{ required: true }]} style={{ width: 180 }}>
              <Select options={[
                { value: 'PERCENTAGE', label: 'Phần trăm (%)' },
                { value: 'FIXED_AMOUNT', label: 'Số tiền cố định' }
              ]} />
            </Form.Item>
            <Form.Item name="discountValue" label="Giá trị giảm" rules={[{ required: true }]} style={{ flex: 1 }}>
              <InputNumber style={{ width: '100%' }} min={0} placeholder={form.getFieldValue('discountType') === 'PERCENTAGE' ? 'VD: 20' : 'VD: 50000'} />
            </Form.Item>
          </Space>
          <Space style={{ width: '100%' }}>
            <Form.Item name="minOrderAmount" label="Đơn tối thiểu" style={{ flex: 1 }}>
              <InputNumber style={{ width: '100%' }} min={0} formatter={v => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')} />
            </Form.Item>
            <Form.Item name="maxDiscount" label="Giảm tối đa" style={{ flex: 1 }}>
              <InputNumber style={{ width: '100%' }} min={0} formatter={v => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')} />
            </Form.Item>
          </Space>
          <Space style={{ width: '100%' }}>
            <Form.Item name="usageLimit" label="Giới hạn lượt dùng" style={{ flex: 1 }}>
              <InputNumber style={{ width: '100%' }} min={1} placeholder="Để trống = không giới hạn" />
            </Form.Item>
            <Form.Item name="isActive" label="Kích hoạt" valuePropName="checked" style={{ flex: 1 }}>
              <Switch />
            </Form.Item>
          </Space>
          <Form.Item name="dateRange" label="Thờ gian áp dụng" rules={[{ required: true, message: 'Chọn thờ gian' }]}>
            <RangePicker showTime format="DD/MM/YYYY HH:mm" style={{ width: '100%' }} />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting} style={{ height: 44, borderRadius: 10 }}>
            {editingId ? 'Cập nhật khuyến mãi' : 'Tạo khuyến mãi'}
          </Button>
        </Form>
      </Modal>
    </div>
  );
}
