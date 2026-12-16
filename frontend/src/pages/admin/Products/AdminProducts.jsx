import { useState, useEffect, useRef } from 'react';
import { Table, Button, Tag, Space, message, Modal, Form, Input, Select, InputNumber, Upload } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined, UploadOutlined, MinusCircleOutlined, HolderOutlined, CloseOutlined } from '@ant-design/icons';
import { getProducts, getProductById, createProduct, updateProduct, deleteProduct, uploadProductImages } from '../../../api/productApi';
import { getFlatCategories } from '../../../api/categoryApi';
import { formatVND, getImageUrl } from '../../../utils/helpers';
import { useAdminSearch } from '../../../utils/adminSearch';
import AdminSearchInput from '../../../components/admin/AdminSearchInput';
import { DndContext, closestCenter, PointerSensor, useSensor, useSensors } from '@dnd-kit/core';
import { SortableContext, useSortable, horizontalListSortingStrategy, arrayMove } from '@dnd-kit/sortable';
import { CSS } from '@dnd-kit/utilities';
import ReactQuill from 'react-quill-new';
import 'react-quill-new/dist/quill.snow.css';

// Component ảnh drag-to-reorder
function SortableImage({ id, file, onRemove }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id });
  const url = file.thumbUrl || (file.originFileObj ? URL.createObjectURL(file.originFileObj) : '');
  return (
    <div ref={setNodeRef} style={{
      transform: CSS.Transform.toString(transform), transition,
      width: 86, height: 86, borderRadius: 8, overflow: 'hidden', position: 'relative',
      border: '1px solid #d9d9d9', background: '#fafafa',
      opacity: isDragging ? 0.5 : 1, cursor: 'grab',
    }} {...attributes} {...listeners}>
      <img src={url} alt="" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
      <div style={{
        position: 'absolute', top: 2, right: 2, background: 'rgba(0,0,0,0.5)', borderRadius: '50%',
        width: 18, height: 18, display: 'flex', alignItems: 'center', justifyContent: 'center',
        cursor: 'pointer', zIndex: 10
      }} onClick={(e) => { e.stopPropagation(); onRemove(); }}>
        <CloseOutlined style={{ color: '#fff', fontSize: 10 }} />
      </div>
      <div style={{
        position: 'absolute', bottom: 0, left: 0, right: 0, background: 'rgba(0,0,0,0.4)',
        color: '#fff', fontSize: 10, textAlign: 'center', padding: '1px 0'
      }}>
        <HolderOutlined /> Kéo thả
      </div>
    </div>
  );
}

// Component chọn ảnh đại diện cho biến thể
function ImageSelector({ fileList, value, onChange }) {
  return (
    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
      {fileList.map((file, idx) => {
        const url = file.thumbUrl || (file.originFileObj ? URL.createObjectURL(file.originFileObj) : '');
        const isSelected = value === idx;
        return (
          <div key={idx} onClick={() => onChange?.(idx)} style={{
            width: 48, height: 48, borderRadius: 6, overflow: 'hidden', cursor: 'pointer',
            border: isSelected ? '3px solid #000000' : '2px solid #e8e8e8',
            opacity: isSelected ? 1 : 0.6, transition: 'all 0.2s',
            position: 'relative'
          }}>
            <img src={url} alt="" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
            {isSelected && (
              <div style={{
                position: 'absolute', bottom: 0, right: 0, background: '#000000',
                borderRadius: '6px 0 0 0', padding: '1px 4px', fontSize: 10, color: '#fff'
              }}>✓</div>
            )}
          </div>
        );
      })}
    </div>
  );
}

// Component danh sách ảnh kéo thả sắp xếp
function DraggableImageList({ fileList, setFileList }) {
  const sensors = useSensors(useSensor(PointerSensor, { activationConstraint: { distance: 5 } }));

  const handleDragEnd = (event) => {
    const { active, over } = event;
    if (active.id !== over?.id) {
      const oldIndex = fileList.findIndex(f => f.uid === active.id);
      const newIndex = fileList.findIndex(f => f.uid === over.id);
      setFileList(arrayMove(fileList, oldIndex, newIndex));
    }
  };

  if (fileList.length === 0) return null;

  return (
    <DndContext sensors={sensors} collisionDetection={closestCenter} onDragEnd={handleDragEnd}>
      <SortableContext items={fileList.map(f => f.uid)} strategy={horizontalListSortingStrategy}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 8 }}>
          {fileList.map((file, idx) => (
            <div key={file.uid} style={{ position: 'relative' }}>
              <SortableImage
                id={file.uid}
                file={file}
                onRemove={() => setFileList(prev => prev.filter(f => f.uid !== file.uid))}
              />
              <div style={{
                position: 'absolute', top: 2, left: 2, background: idx === fileList.length - 1 ? '#e17055' : '#000000',
                borderRadius: 4, padding: '0px 4px', fontSize: 9, color: '#fff', lineHeight: '16px'
              }}>
                {idx === fileList.length - 1 ? 'Size' : `#${idx + 1}`}
              </div>
            </div>
          ))}
        </div>
      </SortableContext>
    </DndContext>
  );
}

// Quill toolbar modules configuration
const quillModules = {
  toolbar: [
    [{ 'header': [1, 2, 3, 4, 5, 6, false] }],
    [{ 'size': ['small', false, 'large', 'huge'] }],
    ['bold', 'italic', 'underline', 'strike'],
    [{ 'color': [] }, { 'background': [] }],
    [{ 'align': [] }],
    [{ 'list': 'ordered' }, { 'list': 'bullet' }],
    [{ 'indent': '-1' }, { 'indent': '+1' }],
    ['blockquote', 'code-block'],
    ['link', 'image'],
    ['clean']
  ]
};

const quillFormats = [
  'header', 'size',
  'bold', 'italic', 'underline', 'strike',
  'color', 'background',
  'align',
  'list', 'indent',
  'blockquote', 'code-block',
  'link', 'image'
];

// Custom wrapper component to integrate ReactQuill with Ant Design Form
function RichTextEditor({ value, onChange }) {
  return (
    <>
      <style>{`
        .admin-quill-editor .ql-container {
          min-height: 180px;
          font-size: 14px;
          border-radius: 0 0 8px 8px;
          border-color: #d9d9d9;
        }
        .admin-quill-editor .ql-toolbar {
          border-radius: 8px 8px 0 0;
          border-color: #d9d9d9;
          background: #fafafa;
        }
        .admin-quill-editor .ql-editor {
          min-height: 150px;
          line-height: 1.8;
        }
        .admin-quill-editor .ql-toolbar .ql-stroke {
          stroke: #555;
        }
        .admin-quill-editor .ql-toolbar .ql-fill {
          fill: #555;
        }
        .admin-quill-editor .ql-toolbar button:hover .ql-stroke,
        .admin-quill-editor .ql-toolbar .ql-picker-label:hover .ql-stroke {
          stroke: #000000;
        }
        .admin-quill-editor .ql-toolbar button:hover .ql-fill,
        .admin-quill-editor .ql-toolbar .ql-picker-label:hover .ql-fill {
          fill: #000000;
        }
        .admin-quill-editor .ql-toolbar button.ql-active .ql-stroke {
          stroke: #000000;
        }
        .admin-quill-editor .ql-toolbar button.ql-active .ql-fill {
          fill: #000000;
        }
        .admin-quill-editor .ql-snow .ql-picker.ql-expanded .ql-picker-label {
          border-color: #000000;
        }
      `}</style>
      <div className="admin-quill-editor">
        <ReactQuill
          theme="snow"
          value={value || ''}
          onChange={onChange}
          modules={quillModules}
          formats={quillFormats}
          placeholder="Nhập mô tả sản phẩm..."
        />
      </div>
    </>
  );
}

// Helper: generate SKU prefix from product name + current date
function generateSkuPrefix(productName) {
  if (!productName || !productName.trim()) return '';
  const words = productName.trim().split(/\s+/);
  // Lấy chữ cái đầu của mỗi từ (tối đa 4), loại bỏ dấu tiếng Việt
  const removeAccents = (str) => str.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D');
  const initials = words.slice(0, 4).map(w => removeAccents(w.charAt(0)).toUpperCase()).join('');
  const now = new Date();
  const day = now.getDate();       // không pad 0
  const month = now.getMonth() + 1; // không pad 0
  const year = String(now.getFullYear()).slice(-2);
  return `${initials}${day}${month}${year}`;
}

export default function AdminProducts() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const { text, setText, keyword } = useAdminSearch();
  const [filterCategory, setFilterCategory] = useState(undefined);
  const [modalOpen, setModalOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [fileList, setFileList] = useState([]);
  const [colorPalette, setColorPalette] = useState([{ name: 'Đen', code: '#000000' }, { name: 'Trắng', code: '#ffffff' }]);
  const [newColorName, setNewColorName] = useState('');
  const [newColorCode, setNewColorCode] = useState('#000000');
  const [editingProduct, setEditingProduct] = useState(null); // null = create mode, object = edit mode
  const [existingImageUrls, setExistingImageUrls] = useState([]); // track existing images when editing
  const [form] = Form.useForm();

  useEffect(() => {
    getFlatCategories().then(r => setCategories(r.data.data)).catch(() => { });
  }, []);

  const reqId = useRef(0);  // chỉ nhận kết quả của lần tìm mới nhất
  const fetchProducts = () => {
    const id = ++reqId.current;
    setLoading(true);
    // keyword khớp tên / thương hiệu / SKU biến thể; categoryId gồm cả danh mục con
    getProducts({ page, size: 10, keyword: keyword || undefined, categoryId: filterCategory })
      .then(r => { if (id !== reqId.current) return; setProducts(r.data.data.content); setTotal(r.data.data.totalElements); })
      .finally(() => setLoading(false));
  };

  useEffect(() => { setPage(0); }, [keyword, filterCategory]);
  useEffect(() => { fetchProducts(); }, [page, keyword, filterCategory]);

  // Open modal for creating new product
  const openCreateModal = () => {
    setEditingProduct(null);
    setExistingImageUrls([]);
    setFileList([]);
    setColorPalette([{ name: 'Đen', code: '#000000' }, { name: 'Trắng', code: '#ffffff' }]);
    form.resetFields();
    setModalOpen(true);
  };

  // Open modal for editing existing product
  const openEditModal = async (product) => {
    try {
      const res = await getProductById(product.id);
      const p = res.data.data;
      setEditingProduct(p);

      // Build existing image file list (for display) and track URLs
      const existingImages = (p.images || []).map((img, idx) => ({
        uid: `existing-${img.id}`,
        name: img.imageUrl,
        status: 'done',
        thumbUrl: getImageUrl(img.imageUrl),
        existingUrl: img.imageUrl, // track original URL
      }));
      setFileList(existingImages);
      setExistingImageUrls((p.images || []).map(img => img.imageUrl));

      // Build color palette from variants
      const colorsFromVariants = (p.variants || [])
        .filter(v => v.color && v.colorCode)
        .map(v => ({ name: v.color, code: v.colorCode }));
      const uniqueColors = [];
      const seenColors = new Set();
      for (const c of colorsFromVariants) {
        if (!seenColors.has(c.name)) {
          seenColors.add(c.name);
          uniqueColors.push(c);
        }
      }
      if (uniqueColors.length > 0) {
        setColorPalette(uniqueColors);
      } else {
        setColorPalette([{ name: 'Đen', code: '#000000' }, { name: 'Trắng', code: '#ffffff' }]);
      }

      // Set form values
      form.setFieldsValue({
        name: p.name,
        categoryId: p.categoryId,
        basePrice: p.basePrice,
        salePrice: p.salePrice,
        description: p.description,
        brand: p.brand,
        material: p.material,
        gender: p.gender,
        isFeatured: p.isFeatured,
        variants: (p.variants || []).map(v => ({
          sku: v.sku || '',
          size: v.size || '',
          color: v.color || '',
          colorCode: v.colorCode || '#000000',
          quantity: v.stockQuantity || 0,
          imageIndex: v.imageIndex,
        })),
      });

      setModalOpen(true);
    } catch (e) {
      message.error('Không thể tải thông tin sản phẩm');
    }
  };

  const handleSubmit = async (values) => {
    setCreating(true);
    try {
      // Separate existing images from new uploads
      const existingFiles = fileList.filter(f => f.existingUrl);
      const newFiles = fileList.filter(f => f.originFileObj);

      let newUploadedUrls = [];
      if (newFiles.length > 0) {
        const files = newFiles.map(f => f.originFileObj);
        const uploadRes = await uploadProductImages(files);
        newUploadedUrls = uploadRes.data.data;
      }

      // Combine: preserve order from fileList
      let newUploadIdx = 0;
      const imageUrls = fileList.map(f => {
        if (f.existingUrl) return f.existingUrl;
        return newUploadedUrls[newUploadIdx++];
      }).filter(Boolean);

      // Build variants from dynamic size list
      const skuPrefix = generateSkuPrefix(values.name);
      const variants = (values.variants || []).map((v, i) => ({
        sku: (v.sku && v.sku.trim()) ? v.sku.trim() : (skuPrefix ? `${skuPrefix}-${String(i + 1).padStart(2, '0')}` : ''),
        size: v.size,
        color: v.color || '',
        colorCode: typeof v.colorCode === 'string' ? v.colorCode : (v.colorCode?.toHexString?.() || '#000000'),
        imageIndex: v.imageIndex != null ? v.imageIndex : null,
        stockQuantity: v.quantity || 0
      }));

      if (variants.length === 0) {
        message.warning('Vui lòng thêm ít nhất 1 kích cỡ');
        setCreating(false);
        return;
      }

      const payload = { ...values, variants, imageUrls };

      if (editingProduct) {
        await updateProduct(editingProduct.id, payload);
        message.success('Cập nhật sản phẩm thành công');
      } else {
        await createProduct(payload);
        message.success('Tạo sản phẩm thành công');
      }
      setModalOpen(false);
      setEditingProduct(null);
      setExistingImageUrls([]);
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

  const columns = [
    { title: 'ID', dataIndex: 'id', width: 60 },
    {
      title: 'Ảnh', dataIndex: 'images', width: 80, render: (imgs) =>
        imgs?.[0] ? <img src={getImageUrl(imgs[0].imageUrl)} alt="" style={{ width: 50, height: 50, objectFit: 'cover', borderRadius: 6 }} /> : '-'
    },
    { title: 'Tên sản phẩm', dataIndex: 'name', render: (t, r) => <div><div style={{ fontWeight: 600 }}>{t}</div><div style={{ fontSize: '0.8rem', color: '#636E72' }}>{r.categoryName}</div></div> },
    { title: 'SKU', dataIndex: 'variants', width: 140, render: (variants) => {
      const skus = variants?.map(v => v.sku).filter(Boolean);
      return skus?.length > 0 ? <div style={{ fontSize: '0.8rem', fontFamily: 'monospace' }}>{skus[0]}{skus.length > 1 && <span style={{ color: '#888' }}> +{skus.length - 1}</span>}</div> : '-';
    }},
    { title: 'Giá', dataIndex: 'basePrice', render: (p, r) => <div>{r.salePrice ? <><span style={{ color: '#e17055' }}>{formatVND(r.salePrice)}</span><br /><s style={{ color: '#b2bec3', fontSize: '0.8rem' }}>{formatVND(p)}</s></> : formatVND(p)}</div> },
    { title: 'Tồn kho', dataIndex: 'totalStock', render: v => <Tag color={v > 10 ? 'green' : v > 0 ? 'orange' : 'red'}>{v}</Tag> },
    { title: 'Nổi bật', dataIndex: 'isFeatured', render: v => v ? <Tag color="purple">Nổi bật</Tag> : '-' },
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
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700, margin: 0, whiteSpace: 'nowrap' }}>Quản Lý Sản Phẩm</h1>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <AdminSearchInput value={text} onChange={setText} placeholder="Tên, thương hiệu hoặc SKU..." />
          <Select placeholder="Danh mục" value={filterCategory} onChange={setFilterCategory} allowClear showSearch
            optionFilterProp="label" style={{ width: 200 }}
            options={categories.map(c => ({ value: c.id, label: c.name }))} />
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreateModal} style={{ borderRadius: 8 }}>
            Thêm sản phẩm
          </Button>
        </div>
      </div>

      <Table columns={columns} dataSource={products} rowKey="id" loading={loading}
        pagination={{ current: page + 1, total, pageSize: 10, onChange: p => setPage(p - 1), showTotal: t => `${t} sản phẩm` }}
        locale={{ emptyText: keyword || filterCategory ? 'Không có sản phẩm nào khớp bộ lọc' : 'Chưa có sản phẩm' }}
        style={{ background: 'white', borderRadius: 12 }} />

      <Modal title={editingProduct ? 'Chỉnh sửa sản phẩm' : 'Thêm sản phẩm'} open={modalOpen} onCancel={() => { setModalOpen(false); setEditingProduct(null); setExistingImageUrls([]); setFileList([]); }} footer={null} width={720}>
        <Form form={form} onFinish={handleSubmit} layout="vertical" style={{ marginTop: 16 }}
          initialValues={{ variants: [{ size: '', color: 'Mặc định', colorCode: '#000000', quantity: 50, sku: '' }] }}>
          <Form.Item name="name" label="Tên sản phẩm" rules={[{ required: true }]}>
            <Input onChange={(e) => {
              const name = e.target.value;
              const prefix = generateSkuPrefix(name);
              const variants = form.getFieldValue('variants') || [];
              const updated = variants.map((v, i) => ({
                ...v,
                sku: prefix ? `${prefix}-${String(i + 1).padStart(2, '0')}` : ''
              }));
              form.setFieldsValue({ variants: updated });
            }} />
          </Form.Item>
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
          <Form.Item name="description" label="Mô tả">
            <RichTextEditor />
          </Form.Item>
          <Space style={{ width: '100%' }}>
            <Form.Item name="brand" label="Thương hiệu" style={{ flex: 1 }}><Input /></Form.Item>
            <Form.Item name="material" label="Chất liệu" style={{ flex: 1 }}><Input /></Form.Item>
          </Space>
          <Form.Item name="gender" label="Giới tính">
            <Select options={[{ value: 'NAM', label: 'Nam' }, { value: 'NU', label: 'Nữ' }, { value: 'UNISEX', label: 'Unisex' }]} />
          </Form.Item>

          <Form.Item label="Hình ảnh sản phẩm">
            <DraggableImageList fileList={fileList} setFileList={setFileList} />
            <Upload
              multiple
              beforeUpload={() => false}
              onChange={({ fileList: newFL }) => setFileList(prev => {
                // Chỉ thêm file mới, giữ thứ tự cũ
                const existIds = new Set(prev.map(f => f.uid));
                const newFiles = newFL.filter(f => !existIds.has(f.uid));
                return [...prev, ...newFiles].slice(0, 15);
              })}
              accept="image/*"
              showUploadList={false}
              disabled={fileList.length >= 15}
            >
              {fileList.length >= 15 ? null : (
                <Button icon={<PlusOutlined />} style={{ borderRadius: 8 }}>Tải ảnh lên</Button>
              )}
            </Upload>
            <div style={{ fontSize: '0.8rem', color: '#888', marginTop: 4 }}>
              Hỗ trợ: JPG, PNG, WEBP. Tối đa 15 ảnh. Kéo giữ để sắp xếp thứ tự. Ảnh cuối cùng = Bảng size.
            </div>
          </Form.Item>

          {/* === Bảng màu sản === */}
          <div style={{ marginBottom: 16 }}>
            <div style={{ fontWeight: 600, marginBottom: 8, fontSize: '0.95rem' }}>Bảng màu</div>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 8 }}>
              {colorPalette.map((c, i) => (
                <Tag key={i} closable onClose={() => {
                    const removedColor = colorPalette[i].name;
                    setColorPalette(prev => prev.filter((_, idx) => idx !== i));
                    // Xóa màu khỏi các biến thể đang dùng màu này
                    const variants = form.getFieldValue('variants') || [];
                    const updated = variants.map(v => v.color === removedColor ? { ...v, color: undefined, colorCode: undefined } : v);
                    form.setFieldsValue({ variants: updated });
                  }}
                  style={{ display: 'flex', alignItems: 'center', gap: 4, padding: '4px 8px', borderRadius: 6, fontSize: '0.85rem' }}>
                  <span style={{ width: 14, height: 14, borderRadius: 3, background: c.code, border: '1px solid #d9d9d9', display: 'inline-block' }} />
                  {c.name}
                </Tag>
              ))}
            </div>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
              <Input
                placeholder="Tên màu mới..."
                value={newColorName}
                onChange={e => setNewColorName(e.target.value)}
                style={{ width: 160 }}
                onPressEnter={() => {
                  if (newColorName.trim()) {
                    setColorPalette(prev => [...prev, { name: newColorName.trim(), code: newColorCode }]);
                    setNewColorName('');
                    setNewColorCode('#000000');
                  }
                }}
              />
              <input type="color" value={newColorCode} onChange={e => setNewColorCode(e.target.value)}
                style={{ width: 36, height: 32, border: '1px solid #d9d9d9', borderRadius: 6, cursor: 'pointer', padding: 2 }} />
              <Button size="small" icon={<PlusOutlined />} onClick={() => {
                if (newColorName.trim()) {
                  setColorPalette(prev => [...prev, { name: newColorName.trim(), code: newColorCode }]);
                  setNewColorName('');
                  setNewColorCode('#000000');
                }
              }}>Thêm màu</Button>
            </div>
            <div style={{ fontSize: '0.8rem', color: '#888', marginTop: 4 }}>Thêm màu sẵn ở đây, sau đó chọn từ dropdown ở biến thể bên dưới.</div>
          </div>

          {/* === Biến thể: Kích cỡ + Màu sắc + Số lượng === */}
          <div style={{ marginBottom: 16 }}>
            <div style={{ fontWeight: 600, marginBottom: 8, fontSize: '0.95rem' }}>Biến thể sản phẩm</div>
            <Form.List name="variants">
              {(fields, { add, remove }) => (
                <>
                  {fields.map(({ key, name, ...restField }, index) => (
                    <div key={key} style={{
                      background: '#f8f9fa', padding: '14px 16px', borderRadius: 10,
                      marginBottom: 10, border: '1px solid #e8e8e8', position: 'relative'
                    }}>
                      {fields.length > 1 && (
                        <MinusCircleOutlined
                          onClick={() => remove(name)}
                          style={{
                            position: 'absolute', top: 8, right: 8,
                            color: '#ff4d4f', fontSize: 16, cursor: 'pointer'
                          }}
                        />
                      )}
                      <div style={{ fontSize: '0.8rem', color: '#888', marginBottom: 8 }}>Biến thể #{index + 1}</div>
                      <div style={{ marginBottom: 8 }}>
                        <Form.Item
                          {...restField}
                          name={[name, 'sku']}
                          style={{ marginBottom: 8 }}
                        >
                          <Input placeholder="Mã SKU (VD: ATID0726-01)" addonBefore="SKU" style={{ fontFamily: 'monospace' }} />
                        </Form.Item>
                      </div>
                      <div style={{ display: 'flex', gap: 12, marginBottom: 8 }}>
                        <Form.Item
                          {...restField}
                          name={[name, 'size']}
                          rules={[{ required: true, message: 'Nhập kích cỡ' }]}
                          style={{ flex: 1, marginBottom: 0 }}
                        >
                          <Input placeholder="Kích cỡ (VD: S, M, L, XL, 38, 39...)" addonBefore="Size" />
                        </Form.Item>
                        <Form.Item
                          {...restField}
                          name={[name, 'quantity']}
                          rules={[{ required: true, message: 'Nhập SL' }]}
                          style={{ width: 150, marginBottom: 0 }}
                        >
                          <InputNumber min={0} placeholder="50" style={{ width: '100%' }} addonBefore="SL" />
                        </Form.Item>
                      </div>
                      <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
                        <Form.Item
                          {...restField}
                          name={[name, 'color']}
                          style={{ flex: 1, marginBottom: 0 }}
                        >
                          <Select
                            placeholder="Chọn màu từ bảng màu"
                            onChange={(val) => {
                              const c = colorPalette.find(cp => cp.name === val);
                              if (c) {
                                const variants = form.getFieldValue('variants');
                                variants[name].colorCode = c.code;
                                form.setFieldsValue({ variants });
                              }
                            }}
                            options={colorPalette.map(c => ({
                              value: c.name,
                              label: (
                                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                                  <span style={{ width: 14, height: 14, borderRadius: 3, background: c.code, border: '1px solid #ddd', display: 'inline-block', flexShrink: 0 }} />
                                  {c.name}
                                </div>
                              )
                            }))}
                          />
                        </Form.Item>
                        <Form.Item name={[name, 'colorCode']} hidden><Input /></Form.Item>
                      </div>
                      {/* Ảnh đại diện cho màu này */}
                      {fileList.length > 0 && (
                        <div style={{ marginTop: 8 }}>
                          <div style={{ fontSize: '0.8rem', color: '#888', marginBottom: 4 }}>Ảnh đại diện màu:</div>
                          <Form.Item
                            {...restField}
                            name={[name, 'imageIndex']}
                            style={{ marginBottom: 0 }}
                          >
                            <ImageSelector fileList={fileList} />
                          </Form.Item>
                        </div>
                      )}
                    </div>
                  ))}
                  <Button
                    type="dashed"
                    onClick={() => {
                      const name = form.getFieldValue('name');
                      const prefix = generateSkuPrefix(name);
                      const variants = form.getFieldValue('variants') || [];
                      const nextIndex = variants.length + 1;
                      add({
                        size: '',
                        color: colorPalette[0]?.name || '',
                        colorCode: colorPalette[0]?.code || '#000000',
                        quantity: 50,
                        sku: prefix ? `${prefix}-${String(nextIndex).padStart(2, '0')}` : ''
                      });
                    }}
                    block
                    icon={<PlusOutlined />}
                    style={{ borderRadius: 8, marginTop: 4, height: 40 }}
                  >
                    + Thêm biến thể
                  </Button>
                </>
              )}
            </Form.List>
          </div>

          <Form.Item name="isFeatured" label="Nổi bật"><Select options={[{ value: true, label: 'Có' }, { value: false, label: 'Không' }]} /></Form.Item>
          <Button type="primary" htmlType="submit" block loading={creating} style={{ height: 44, borderRadius: 10 }}>{editingProduct ? 'Cập nhật sản phẩm' : 'Tạo sản phẩm'}</Button>
        </Form>
      </Modal>
    </div>
  );
}
