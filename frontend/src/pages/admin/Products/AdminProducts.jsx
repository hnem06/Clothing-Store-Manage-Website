import { useState, useEffect } from 'react';
import { Table, Button, Tag, Space, message, Modal, Form, Input, Select, InputNumber } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import { getProducts, createProduct, deleteProduct } from '../../../api/productApi';
import { getFlatCategories } from '../../../api/categoryApi';
import { formatVND } from '../../../utils/helpers';

export default function AdminProducts() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [form] = Form.useForm();

  useEffect(() => {
    getFlatCategories().then(r => setCategories(r.data.data)).catch(() => {});
  }, []);

  const fetchProducts = () => {
    setLoading(true);
    getProducts({ page, size: 10 })
      .then(r => { setProducts(r.data.data.content); setTotal(r.data.data.totalElements); })
      .finally(() => setLoading(false));
  };

  useEffect(() => { fetchProducts(); }, [page]);

  const handleCreate = async (values) => {
    setCreating(true);
    try {
      await createProduct({
        ...values,
        variants: [
          { size: 'M', color: 'Mặc định', colorCode: '#000000', stockQuantity: values.stockQuantity || 50 },
          { size: 'L', color: 'Mặc định', colorCode: '#000000', stockQuantity: values.stockQuantity || 50 },
          { size: 'XL', color: 'Mặc định', colorCode: '#000000', stockQuantity: values.stockQuantity || 50 }
        ],
        imageUrls: values.imageUrl ? [values.imageUrl] : []
      });
      message.success('Tạo sản phẩm thành công');
      setModalOpen(false);
      form.resetFields();
      fetchProducts();
    } catch (e) { message.error(e.response?.data?.message || 'Lỗi'); }
    finally { setCreating(false); }
  };

  const handleDelete = (id) => {
    Modal.confirm({
      title: 'Xác nhận xóa?', content: 'Sản phẩm sẽ bị soft-delete',
      onOk: async () => {
        try { await deleteProduct(id); message.success('Đã xóa'); fetchProducts(); }
        catch (e) { message.error('Lỗi xóa'); }
      }
    });
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    { title: 'Ảnh', dataIndex: 'images', width: 80, render: (imgs) =>
      imgs?.[0] ? <img src={imgs[0].imageUrl} alt="" style={{ width: 50, height: 50, objectFit: 'cover', borderRadius: 6 }} /> : '-' },
    { title: 'Tên sản phẩm', dataIndex: 'name', render: (t, r) => <div><div style={{ fontWeight: 600 }}>{t}</div><div style={{ fontSize: '0.8rem', color: '#636E72' }}>{r.categoryName}</div></div> },
    { title: 'Giá', dataIndex: 'basePrice', render: (p, r) => <div>{r.salePrice ? <><span style={{ color: '#e17055' }}>{formatVND(r.salePrice)}</span><br/><s style={{ color: '#b2bec3', fontSize: '0.8rem' }}>{formatVND(p)}</s></> : formatVND(p)}</div> },
    { title: 'Tồn kho', dataIndex: 'totalStock', render: v => <Tag color={v > 10 ? 'green' : v > 0 ? 'orange' : 'red'}>{v}</Tag> },
    { title: 'Nổi bật', dataIndex: 'isFeatured', render: v => v ? <Tag color="purple">⭐ Nổi bật</Tag> : '-' },
    { title: '', key: 'actions', width: 100, render: (_, r) => (
      <Space>
        <Button type="text" danger icon={<DeleteOutlined />} onClick={() => handleDelete(r.id)} />
      </Space>
    )},
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700 }}>📦 Quản Lý Sản Phẩm</h1>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setModalOpen(true)} style={{ borderRadius: 8 }}>
          Thêm sản phẩm
        </Button>
      </div>

      <Table columns={columns} dataSource={products} rowKey="id" loading={loading}
        pagination={{ current: page + 1, total, pageSize: 10, onChange: p => setPage(p - 1) }}
        style={{ background: 'white', borderRadius: 12 }} />

      <Modal title="Thêm sản phẩm" open={modalOpen} onCancel={() => setModalOpen(false)} footer={null} width={600}>
        <Form form={form} onFinish={handleCreate} layout="vertical" style={{ marginTop: 16 }}>
          <Form.Item name="name" label="Tên sản phẩm" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="categoryId" label="Danh mục" rules={[{ required: true }]}>
            <Select options={categories.map(c => ({ value: c.id, label: c.name }))} />
          </Form.Item>
          <Space style={{ width: '100%' }}>
            <Form.Item name="basePrice" label="Giá gốc" rules={[{ required: true }]} style={{ flex: 1 }}>
              <InputNumber style={{ width: '100%' }} formatter={v => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')} />
            </Form.Item>
            <Form.Item name="salePrice" label="Giá KM" style={{ flex: 1 }}>
              <InputNumber style={{ width: '100%' }} formatter={v => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')} />
            </Form.Item>
          </Space>
          <Form.Item name="description" label="Mô tả"><Input.TextArea rows={3} /></Form.Item>
          <Space style={{ width: '100%' }}>
            <Form.Item name="brand" label="Thương hiệu" style={{ flex: 1 }}><Input /></Form.Item>
            <Form.Item name="material" label="Chất liệu" style={{ flex: 1 }}><Input /></Form.Item>
          </Space>
          <Form.Item name="gender" label="Giới tính">
            <Select options={[{ value: 'NAM', label: 'Nam' }, { value: 'NU', label: 'Nữ' }, { value: 'UNISEX', label: 'Unisex' }]} />
          </Form.Item>
          <Form.Item name="imageUrl" label="URL hình ảnh"><Input placeholder="https://..." /></Form.Item>
          <Form.Item name="stockQuantity" label="Số lượng mỗi size"><InputNumber min={0} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="isFeatured" label="Nổi bật"><Select options={[{ value: true, label: 'Có' }, { value: false, label: 'Không' }]} /></Form.Item>
          <Button type="primary" htmlType="submit" block loading={creating} style={{ height: 44, borderRadius: 10 }}>Tạo sản phẩm</Button>
        </Form>
      </Modal>
    </div>
  );
}
