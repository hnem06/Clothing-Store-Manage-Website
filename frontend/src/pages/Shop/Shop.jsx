import { useState, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Row, Col, Select, Input, Slider, Spin, Pagination, Empty, Tag } from 'antd';
import { SearchOutlined } from '@ant-design/icons';
import { getProducts } from '../../api/productApi';
import { getFlatCategories } from '../../api/categoryApi';
import { formatVND, getImageUrl } from '../../utils/helpers';

export default function Shop() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [total, setTotal] = useState(0);
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();

  const page = parseInt(searchParams.get('page') || '0');
  const categoryId = searchParams.get('category') || undefined;
  const gender = searchParams.get('gender') || undefined;
  const keyword = searchParams.get('keyword') || '';
  const sort = searchParams.get('sort') || 'newest';

  useEffect(() => {
    getFlatCategories().then(r => setCategories(r.data.data)).catch(() => { });
  }, []);

  useEffect(() => {
    setLoading(true);
    getProducts({ page, size: 12, categoryId, gender, keyword: keyword || undefined, sort })
      .then(r => {
        setProducts(r.data.data.content);
        setTotal(r.data.data.totalElements);
      })
      .finally(() => setLoading(false));
  }, [page, categoryId, gender, keyword, sort]);

  const updateFilter = (key, value) => {
    const params = Object.fromEntries(searchParams);
    if (value) params[key] = value; else delete params[key];
    params.page = '0';
    setSearchParams(params);
  };

  return (
    <div className="section">
      <div className="container">
        <div style={{ marginBottom: 32 }}>
          <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>Tất Cả Sản Phẩm</h1>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12, background: 'white', padding: 20, borderRadius: 12, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
            <Input prefix={<SearchOutlined />} placeholder="Tìm kiếm sản phẩm..." value={keyword}
              onChange={e => updateFilter('keyword', e.target.value)} style={{ width: 240, borderRadius: 8 }} allowClear />
            <Select placeholder="Danh mục" value={categoryId} onChange={v => updateFilter('category', v)}
              allowClear style={{ width: 160 }}
              options={categories.map(c => ({ value: String(c.id), label: c.name }))} />
            <Select placeholder="Giới tính" value={gender} onChange={v => updateFilter('gender', v)}
              allowClear style={{ width: 130 }}
              options={[{ value: 'NAM', label: 'Nam' }, { value: 'NU', label: 'Nữ' }, { value: 'UNISEX', label: 'Unisex' }]} />
            <Select value={sort} onChange={v => updateFilter('sort', v)} style={{ width: 160 }}
              options={[{ value: 'newest', label: 'Mới nhất' }, { value: 'price_asc', label: 'Giá thấp → cao' },
              { value: 'price_desc', label: 'Giá cao → thấp' }, { value: 'popular', label: 'Phổ biến' }]} />
          </div>
          {(categoryId || gender || keyword) && (
            <div style={{ marginTop: 12, display: 'flex', gap: 8, alignItems: 'center' }}>
              <span style={{ color: '#636E72', fontSize: '0.85rem' }}>Bộ lọc:</span>
              {keyword && <Tag closable onClose={() => updateFilter('keyword', '')}>"{keyword}"</Tag>}
              {categoryId && <Tag closable onClose={() => updateFilter('category', '')} color="purple">
                {categories.find(c => String(c.id) === categoryId)?.name}
              </Tag>}
              {gender && <Tag closable onClose={() => updateFilter('gender', '')} color="blue">{gender}</Tag>}
            </div>
          )}
        </div>

        {loading ? (
          <div style={{ textAlign: 'center', padding: 80 }}><Spin size="large" /></div>
        ) : products.length === 0 ? (
          <Empty description="Không tìm thấy sản phẩm" style={{ padding: 80 }} />
        ) : (
          <>
            <div style={{ marginBottom: 16, color: '#636E72' }}>Tìm thấy <strong>{total}</strong> sản phẩm</div>
            <Row gutter={[20, 20]}>
              {products.map(p => (
                <Col xs={12} sm={8} md={6} key={p.id}>
                  <div className="product-card" onClick={() => navigate(`/product/${p.slug}`)}>
                    <div className="image-wrapper">
                      {p.images?.[0] && <img src={getImageUrl(p.images[0].imageUrl)} alt={p.name} />}
                      {p.salePrice && (
                        <span className="sale-badge">-{Math.round((1 - p.salePrice / p.basePrice) * 100)}%</span>
                      )}
                    </div>
                    <div className="info">
                      <div className="category">{p.categoryName}</div>
                      <div className="name">{p.name}</div>
                      <div className="price-row">
                        <span className="price">{formatVND(p.salePrice || p.basePrice)}</span>
                        {p.salePrice && <span className="original-price">{formatVND(p.basePrice)}</span>}
                      </div>
                    </div>
                  </div>
                </Col>
              ))}
            </Row>
            <div style={{ textAlign: 'center', marginTop: 40 }}>
              <Pagination current={page + 1} total={total} pageSize={12}
                onChange={(p) => updateFilter('page', String(p - 1))}
                showSizeChanger={false} />
            </div>
          </>
        )}
      </div>
    </div>
  );
}
