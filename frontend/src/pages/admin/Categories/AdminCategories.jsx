import { useState, useEffect } from 'react';
import { Table, Tag, Button, Modal, Form, Input, Select, message, Space, Popconfirm, Upload, Image } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, UploadOutlined } from '@ant-design/icons';
import { getCategories, getFlatCategories, createCategory, updateCategory, deleteCategory } from '../../../api/categoryApi';
import { getImageUrl } from '../../../utils/helpers';
import { useAdminSearch, matchesKeyword } from '../../../utils/adminSearch';
import AdminSearchInput from '../../../components/admin/AdminSearchInput';

export default function AdminCategories() {
  const [categories, setCategories] = useState([]);
  const [flatCategories, setFlatCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState(null);
  const [imageFile, setImageFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState(null);
  const [form] = Form.useForm();
  const { text, setText, keyword } = useAdminSearch(200);

  const fetchCategories = async () => {
    setLoading(true);
    try {
      const [res, flatRes] = await Promise.all([getCategories(), getFlatCategories()]);
      setCategories(res.data.data);
      setFlatCategories(flatRes.data.data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchCategories(); }, []);

  const openCreate = () => {
    setEditingCategory(null);
    setImageFile(null);
    setPreviewUrl(null);
    form.resetFields();
    setModalOpen(true);
  };

  const openEdit = (cat) => {
    setEditingCategory(cat);
    setImageFile(null);
    setPreviewUrl(cat.imageUrl ? getImageUrl(cat.imageUrl) : null);
    form.setFieldsValue({ name: cat.name, description: cat.description, parentId: null });
    setModalOpen(true);
  };

  const handleSubmit = async (values) => {
    try {
      const data = {
        name: values.name,
        description: values.description,
        parentId: values.parentId || null,
        image: imageFile
      };
      if (editingCategory) {
        await updateCategory(editingCategory.id, data);
        message.success('Cập nhật danh mục thành công');
      } else {
        await createCategory(data);
        message.success('Tạo danh mục thành công');
      }
      setModalOpen(false);
      fetchCategories();
    } catch (e) {
      message.error(e.response?.data?.message || 'Có lỗi xảy ra');
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteCategory(id);
      message.success('Xóa danh mục thành công');
      fetchCategories();
    } catch (e) {
      message.error(e.response?.data?.message || 'Không thể xóa danh mục này');
    }
  };

  const childrenOf = (record) => (record.children || []).map(c => (typeof c === 'string'
    ? flatCategories.find(fc => c.includes(`id=${fc.id}`)) || { id: c, name: c }
    : c));
  const hit = (c) => matchesKeyword(keyword, c.name, c.slug, c.description);

  const handleImageChange = (info) => {
    const file = info.file?.originFileObj || info.file;
    if (file) {
      setImageFile(file);
      setPreviewUrl(URL.createObjectURL(file));
    }
  };

  const expandedRowRender = (record) => {
    if (!record.children || record.children.length === 0) return null;
    const childColumns = [
      { title: 'ID', dataIndex: 'id', width: 60 },
      {
        title: 'Ảnh', dataIndex: 'imageUrl', width: 80,
        render: v => v ? <Image src={getImageUrl(v)} width={40} height={40} style={{ objectFit: 'cover', borderRadius: 6 }} /> : <span style={{ color: '#aaa' }}>—</span>
      },
      { title: 'Tên sub-category', dataIndex: 'name', render: v => <span style={{ paddingLeft: 8 }}>↳ {v}</span> },
      { title: 'Slug', dataIndex: 'slug', render: v => <code style={{ background: '#f5f5f5', padding: '2px 6px', borderRadius: 4 }}>{v}</code> },
      { title: 'Mô tả', dataIndex: 'description' },
      {
        title: 'Hành động', key: 'actions', render: (_, cat) => (
          <Space>
            <Button size="small" icon={<EditOutlined />} onClick={() => openEdit(cat)}>Sửa</Button>
            <Popconfirm title="Xóa danh mục này?" onConfirm={() => handleDelete(cat.id)} okText="Xóa" cancelText="Hủy">
              <Button size="small" danger icon={<DeleteOutlined />}>Xóa</Button>
            </Popconfirm>
          </Space>
        )
      }
    ];
    const childData = childrenOf(record).filter(c => !keyword || record._parentMatched || hit(c));
    return (
      <Table columns={childColumns} dataSource={childData} pagination={false} rowKey="id"
        size="small" style={{ marginLeft: 24 }} />
    );
  };

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    {
      title: 'Ảnh', dataIndex: 'imageUrl', width: 80,
      render: v => v ? <Image src={getImageUrl(v)} width={50} height={50} style={{ objectFit: 'cover', borderRadius: 8 }} /> : <span style={{ color: '#aaa', fontSize: 12 }}>Chưa có ảnh</span>
    },
    { title: 'Tên danh mục', dataIndex: 'name', render: v => <strong>{v}</strong> },
    { title: 'Slug', dataIndex: 'slug', render: v => <code style={{ background: '#f5f5f5', padding: '2px 6px', borderRadius: 4, fontSize: 12 }}>{v}</code> },
    { title: 'Mô tả', dataIndex: 'description', ellipsis: true },
    {
      title: 'Sub-categories', dataIndex: 'children',
      render: (children) => <Tag color="blue">{(children || []).length} mục con</Tag>
    },
    {
      title: 'Hành động', key: 'actions', render: (_, cat) => (
        <Space>
          <Button size="small" icon={<EditOutlined />} onClick={() => openEdit(cat)}>Sửa</Button>
          <Popconfirm title="Xóa danh mục này?" description="Chỉ xóa được khi danh mục không còn sản phẩm đang bán và không còn danh mục con."
            onConfirm={() => handleDelete(cat.id)} okText="Xóa" cancelText="Hủy">
            <Button size="small" danger icon={<DeleteOutlined />}>Xóa</Button>
          </Popconfirm>
        </Space>
      )
    }
  ];

  // Lọc cây danh mục: giữ danh mục cha nếu chính nó khớp hoặc có danh mục con khớp
  const shown = categories
    .map(c => ({ ...c, _parentMatched: hit(c) }))
    .filter(c => !keyword || c._parentMatched || childrenOf(c).some(hit));

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24, flexWrap: 'wrap', gap: 12 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, margin: 0, whiteSpace: 'nowrap' }}>Quản Lý Danh Mục</h1>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
        <AdminSearchInput value={text} onChange={setText} placeholder="Tên, slug, mô tả danh mục..." />
        <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}
          style={{ background: 'linear-gradient(135deg, #000000, #4c4546)', border: 'none', borderRadius: 8 }}>
          Thêm danh mục
        </Button>
        </div>
      </div>

      <Table
        columns={columns}
        dataSource={shown}
        rowKey="id"
        loading={loading}
        pagination={false}
        locale={{ emptyText: keyword ? `Không có danh mục nào khớp “${keyword}”` : 'Chưa có danh mục' }}
        expandable={{
          expandedRowRender, rowExpandable: r => r.children && r.children.length > 0,
          // đang tìm → tự mở các danh mục cha có danh mục con khớp
          ...(keyword ? { expandedRowKeys: shown.filter(c => childrenOf(c).some(hit)).map(c => c.id) } : {}),
        }}
        style={{ background: 'white', borderRadius: 12 }}
      />

      <Modal
        title={editingCategory ? 'Chỉnh sửa danh mục' : 'Thêm danh mục mới'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => form.submit()}
        okText={editingCategory ? 'Lưu thay đổi' : 'Tạo mới'}
        cancelText="Hủy"
      >
        <Form form={form} layout="vertical" onFinish={handleSubmit} style={{ marginTop: 16 }}>
          <Form.Item name="name" label="Tên danh mục" rules={[{ required: true, message: 'Vui lòng nhập tên' }]}>
            <Input placeholder="VD: Áo thun, Quần jean..." />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input.TextArea rows={3} placeholder="Mô tả ngắn về danh mục..." />
          </Form.Item>

          <Form.Item label="Hình ảnh danh mục">
            <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
              {previewUrl && (
                <Image
                  src={previewUrl}
                  width={100}
                  height={100}
                  style={{ objectFit: 'cover', borderRadius: 8, border: '1px solid #d9d9d9' }}
                />
              )}
              <Upload
                accept="image/*"
                showUploadList={false}
                beforeUpload={() => false}
                onChange={handleImageChange}
              >
                <Button icon={<UploadOutlined />}>
                  {previewUrl ? 'Đổi ảnh' : 'Tải ảnh lên'}
                </Button>
              </Upload>
              {previewUrl && (
                <Button danger size="small" onClick={() => { setImageFile(null); setPreviewUrl(null); }}>
                  Xóa ảnh
                </Button>
              )}
            </div>
          </Form.Item>

          {!editingCategory && (
            <Form.Item name="parentId" label="Danh mục cha (nếu là sub-category)">
              <Select allowClear placeholder="Chọn danh mục cha (để trống nếu là cha)">
                {categories.map(cat => (
                  <Select.Option key={cat.id} value={cat.id}>{cat.name}</Select.Option>
                ))}
              </Select>
            </Form.Item>
          )}
        </Form>
      </Modal>
    </div>
  );
}
