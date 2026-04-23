import { useState, useEffect } from 'react';
import { Table, Button, Tag, Space, message, Modal, Form, Input, Select, InputNumber, Upload } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, UploadOutlined, InboxOutlined } from '@ant-design/icons';
import { getProducts, createProduct, deleteProduct, uploadProductImages } from '../../../api/productApi';
import { getFlatCategories } from '../../../api/categoryApi';
import { formatVND, getImageUrl } from '../../../utils/helpers';

const { Dragger } = Upload;

export default function AdminProducts() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [fileList, setFileList] = useState([]);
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
      // Upload images first if any
      let imageUrls = [];
      if (fileList.length > 0) {
        const files = fileList.map(f => f.originFileObj);
        const uploadRes = await uploadProductImages(files);
        imageUrls = uploadRes.data.data; // Returns array of URL paths like ["/uploads/xxx.jpg"]
      }

      await createProduct({
        ...values,
        variants: [
          { size: 'M', color: 'Mặc định', colorCode: '#000000', stockQuantity: values.stockQuantity || 50 },
          { size: 'L', color: 'Mặc định', colorCode: '#000000', stockQuantity: values.stockQuantity || 50 },
          { size: 'XL', color: 'Mặc định', colorCode: '#000000', stockQuantity: values.stockQuantity || 50 }
        ],
        imageUrls: imageUrls
      });
      message.success('Tạo sản phẩm thành công');
      setModalOpen(false);
      form.resetFields();
      setFileList([]);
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

  const uploadProps = {
    multiple: true,
    fileList,
    beforeUpload: () => false, // Prevent auto upload, we handle it manually
    onChange: ({ fileList: newFileList }) => {
      setFileList(newFileList);
    },
    accept: 'image/*',
    listType: 'picture-card',
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    { title: 'Ảnh', dataIndex: 'images', width: 80, render: (imgs) =>
      imgs?.[0] ? <img src={getImageUrl(imgs[0].imageUrl)} alt="" style={{ width: 50, height: 50, objectFit: 'cover', borderRadius: 6 }} /> : '-' },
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

      <Modal title="Thêm sản phẩm" open={modalOpen} onCancel={() => { setModalOpen(false); setFileList([]); }} footer={null} width={600}>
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

          <Form.Item label="Hình ảnh sản phẩm">
            <Upload {...uploadProps}>
              {fileList.length >= 5 ? null : (
                <div>
                  <PlusOutlined />
                  <div style={{ marginTop: 8 }}>Tải ảnh lên</div>
                </div>
              )}
            </Upload>
            <div style={{ fontSize: '0.8rem', color: '#888', marginTop: 4 }}>
              Hỗ trợ: JPG, PNG, WEBP. Tối đa 5 ảnh, mỗi ảnh ≤ 10MB
            </div>
          </Form.Item>

          <Form.Item name="stockQuantity" label="Số lượng mỗi size"><InputNumber min={0} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="isFeatured" label="Nổi bật"><Select options={[{ value: true, label: 'Có' }, { value: false, label: 'Không' }]} /></Form.Item>
          <Button type="primary" htmlType="submit" block loading={creating} style={{ height: 44, borderRadius: 10 }}>Tạo sản phẩm</Button>
        </Form>
      </Modal>
    </div>
  );
}
