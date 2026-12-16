import { useState, useEffect, useRef } from 'react';
import { Table, Button, Tag, Space, message, Modal, Form, Input, InputNumber, Select, Tabs } from 'antd';
import { PlusOutlined } from '@ant-design/icons';
import { getInventoryLogs, getLowStock, createInventoryLog } from '../../../api/inventoryApi';
import dayjs from 'dayjs';
import { useAdminSearch, matchesKeyword } from '../../../utils/adminSearch';
import AdminSearchInput from '../../../components/admin/AdminSearchInput';

const { TabPane } = Tabs;

const TYPE_MAP = {
  IMPORT: { label: 'Nhập kho', color: 'green' },
  EXPORT: { label: 'Xuất kho', color: 'red' },
  ADJUSTMENT: { label: 'Điều chỉnh', color: 'blue' },
  RETURN: { label: 'Trả hàng', color: 'orange' },
};

export default function AdminInventory() {
  const [logs, setLogs] = useState([]);
  const [lowStock, setLowStock] = useState([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const { text, setText, keyword } = useAdminSearch();
  const [type, setType] = useState(undefined);
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm();

  const reqId = useRef(0);  // chỉ nhận kết quả của lần tìm mới nhất
  const fetchLogs = () => {
    const id = ++reqId.current;
    setLoading(true);
    getInventoryLogs({ page, size: 20, keyword: keyword || undefined, type })
      .then(r => {
        if (id !== reqId.current) return;
        const data = r.data.data;
        setLogs(data.content || []);
        setTotal(data.totalElements || 0);
      })
      .catch(() => message.error('Không thể tải lịch sử kho'))
      .finally(() => setLoading(false));
  };

  const fetchLowStock = () => {
    getLowStock(10)
      .then(r => setLowStock(r.data.data || []))
      .catch(() => { });
  };

  useEffect(() => { setPage(0); }, [keyword, type]);
  useEffect(() => { fetchLogs(); }, [page, keyword, type]);
  const lowStockShown = lowStock.filter(r => matchesKeyword(keyword, r.productName, r.variantSku, r.color, r.size));
  useEffect(() => { fetchLowStock(); }, []);

  const handleSubmit = async (values) => {
    setSubmitting(true);
    try {
      await createInventoryLog(values);
      message.success('Ghi nhận thành công');
      setModalOpen(false);
      form.resetFields();
      fetchLogs();
      fetchLowStock();
    } catch (e) {
      message.error(e.response?.data?.message || 'Lỗi');
    } finally {
      setSubmitting(false);
    }
  };

  const logColumns = [
    {
      title: 'Sản phẩm',
      render: (_, r) => (
        <div>
          <div style={{ fontWeight: 600 }}>{r.productName}</div>
          <div style={{ fontSize: '0.8rem', color: '#888' }}>{r.variantSku} · {r.size} / {r.color}</div>
        </div>
      )
    },
    {
      title: 'Loại',
      dataIndex: 'type',
      render: (t) => {
        const info = TYPE_MAP[t] || { label: t, color: 'default' };
        return <Tag color={info.color}>{info.label}</Tag>;
      }
    },
    { title: 'Số lượng', dataIndex: 'quantity', render: (v) => <span style={{ fontWeight: 600 }}>{v}</span> },
    { title: 'Tồn hiện tại', dataIndex: 'currentStock', render: (v) => <Tag color={v > 10 ? 'green' : v > 0 ? 'orange' : 'red'}>{v}</Tag> },
    { title: 'Ghi chú', dataIndex: 'note', render: (v) => v || '-' },
    { title: 'Ngưởi thực hiện', dataIndex: 'createdByName' },
    { title: 'Ngày', dataIndex: 'createdAt', render: (v) => dayjs(v).format('DD/MM/YYYY HH:mm') },
  ];

  const lowStockColumns = [
    {
      title: 'Sản phẩm',
      render: (_, r) => (
        <div>
          <div style={{ fontWeight: 600 }}>{r.productName}</div>
          <div style={{ fontSize: '0.8rem', color: '#888' }}>{r.variantSku} · {r.size} / {r.color}</div>
        </div>
      )
    },
    { title: 'Tồn kho', dataIndex: 'currentStock', render: (v) => <Tag color="red">{v}</Tag> },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, margin: 0, whiteSpace: 'nowrap' }}>Quản Lý Kho Hàng</h1>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <AdminSearchInput value={text} onChange={setText} placeholder="SKU, tên sản phẩm, ghi chú (mã đơn)..." />
        <Select placeholder="Loại phiếu" value={type} onChange={setType} allowClear style={{ width: 150 }}
          options={Object.entries(TYPE_MAP).map(([value, v]) => ({ value, label: v.label }))} />
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setModalOpen(true)} style={{ borderRadius: 8 }}>
          Ghi nhận kho
        </Button>
        </div>
      </div>

      <Tabs defaultActiveKey="logs">
        <TabPane tab="Lịch sử kho" key="logs">
          <Table
            columns={logColumns}
            dataSource={logs}
            rowKey="id"
            loading={loading}
            pagination={{ current: page + 1, total, pageSize: 20, onChange: p => setPage(p - 1), showTotal: t => `${t} phiếu kho` }}
            locale={{ emptyText: keyword || type ? 'Không có phiếu kho nào khớp bộ lọc' : 'Chưa có phiếu kho' }}
            style={{ background: 'white', borderRadius: 12 }}
          />
        </TabPane>
        <TabPane tab={`Sắp hết hàng (${lowStockShown.length})`} key="low-stock">
          <Table
            columns={lowStockColumns}
            dataSource={lowStockShown}
            rowKey="variantId"
            style={{ background: 'white', borderRadius: 12 }}
            pagination={false}
          />
        </TabPane>
      </Tabs>

      <Modal
        title="Ghi nhận kho"
        open={modalOpen}
        onCancel={() => { setModalOpen(false); form.resetFields(); }}
        footer={null}
        width={500}
      >
        <Form form={form} onFinish={handleSubmit} layout="vertical" style={{ marginTop: 16 }}
          initialValues={{ type: 'IMPORT', quantity: 1 }}>
          <Form.Item name="variantId" label="ID Biến thể" rules={[{ required: true, message: 'Nhập ID biến thể' }]}>
            <InputNumber style={{ width: '100%' }} min={1} placeholder="VD: 123" />
          </Form.Item>
          <Form.Item name="type" label="Loại" rules={[{ required: true }]}>
            <Select options={[
              { value: 'IMPORT', label: 'Nhập kho' },
              { value: 'EXPORT', label: 'Xuất kho' },
              { value: 'ADJUSTMENT', label: 'Điều chỉnh tồn kho' },
              { value: 'RETURN', label: 'Trả hàng' }
            ]} />
          </Form.Item>
          <Form.Item name="quantity" label="Số lượng" rules={[{ required: true }]}>
            <InputNumber style={{ width: '100%' }} min={1} />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting} style={{ height: 44, borderRadius: 10 }}>
            Ghi nhận
          </Button>
        </Form>
      </Modal>
    </div>
  );
}
