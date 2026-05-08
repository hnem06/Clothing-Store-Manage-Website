import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Row, Col, Button, Spin, Tag } from 'antd';
import { RightOutlined, FireOutlined, ThunderboltOutlined } from '@ant-design/icons';
import { getFeaturedProducts, getProducts } from '../../api/productApi';
import { getCategories } from '../../api/categoryApi';
import { formatVND, getImageUrl } from '../../utils/helpers';

export default function Home() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [categoryProducts, setCategoryProducts] = useState({});
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    Promise.all([
      getFeaturedProducts().then(r => setProducts(r.data.data)),
      getCategories().then(r => {
        const cats = r.data.data;
        setCategories(cats);
        return cats;
      })
    ]).then(([, cats]) => {
      // Lấy sản phẩm cho mỗi danh mục (tối đa 8 SP mới nhất)
      const allCats = cats.flatMap(c => c.children?.length > 0 ? c.children : [c]);
      const fetches = allCats.map(cat =>
        getProducts({ categoryId: cat.id, size: 8, sort: 'newest' })
          .then(r => ({ catId: cat.id, products: r.data.data?.content || [] }))
          .catch(() => ({ catId: cat.id, products: [] }))
      );
      return Promise.all(fetches);
    }).then(results => {
      const map = {};
      results.forEach(r => { map[r.catId] = r.products; });
      setCategoryProducts(map);
    }).finally(() => setLoading(false));
  }, []);

  // Danh mục có sản phẩm
  const displayCategories = categories
    .flatMap(c => c.children?.length > 0 ? c.children : [c])
    .filter(c => categoryProducts[c.id]?.length > 0);

  // Product card component dùng chung
  const ProductCard = ({ p }) => (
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
  );

  return (
    <div>
      {/* Hero */}
      <div className="hero">
        <div className="container" style={{ position: 'relative', zIndex: 1 }}>
          <Tag color="#FD79A8" style={{ marginBottom: 16, fontSize: '0.85rem', padding: '4px 16px', borderRadius: 20, border: 'none' }}>
            <ThunderboltOutlined /> Bộ sưu tập mới 2026
          </Tag>
          <h1>Thời Trang Đẳng Cấp<br />Phong Cách Của Bạn</h1>
          <p>Khám phá bộ sưu tập mới nhất với chất liệu cao cấp, thiết kế độc đáo và giá cả hợp lý.</p>
          <Button type="primary" size="large" icon={<RightOutlined />}
            onClick={() => navigate('/products')}
            style={{ marginTop: 28, height: 50, padding: '0 40px', fontSize: '1rem', borderRadius: 25, background: 'white', color: '#6C5CE7', border: 'none', fontWeight: 600 }}>
            Mua sắm ngay
          </Button>
        </div>
      </div>

      {/* Featured Products */}
      <div className="section" style={{ background: 'white' }}>
        <div className="container">
          <h2 className="section-title"><FireOutlined style={{ color: '#FD79A8' }} /> Sản Phẩm Nổi Bật</h2>
          {loading ? (
            <div style={{ textAlign: 'center', padding: 60 }}><Spin size="large" /></div>
          ) : (
            <Row gutter={[20, 20]}>
              {products.map(p => (
                <Col xs={12} sm={8} md={6} key={p.id}>
                  <ProductCard p={p} />
                </Col>
              ))}
            </Row>
          )}
          <div style={{ textAlign: 'center', marginTop: 40 }}>
            <Button type="primary" size="large" onClick={() => navigate('/products')}
              style={{ borderRadius: 25, height: 48, padding: '0 48px', fontWeight: 600 }}>
              Xem tất cả sản phẩm <RightOutlined />
            </Button>
          </div>
        </div>
      </div>

      {/* Category Sections — Mỗi danh mục 1 section riêng */}
      {!loading && displayCategories.map((cat, idx) => (
        <div className="section" key={cat.id} style={{ background: idx % 2 === 0 ? '#f8f9fa' : 'white' }}>
          <div className="container">
            <h2 className="section-title">{cat.name}</h2>
            <div style={{ display: 'flex', gap: 20, alignItems: 'stretch' }}>

              {/* Banner danh mục bên trái */}
              {cat.imageUrl && (
                <div
                  onClick={() => navigate(`/products?category=${cat.id}`)}
                  style={{
                    flex: '0 0 220px', borderRadius: 16, overflow: 'hidden',
                    position: 'relative', cursor: 'pointer',
                    display: 'flex', flexDirection: 'column'
                  }}
                >
                  <img src={getImageUrl(cat.imageUrl)} alt={cat.name}
                    style={{ width: '100%', height: '100%', objectFit: 'cover', position: 'absolute', inset: 0 }} />
                  <div style={{
                    position: 'absolute', inset: 0,
                    background: 'linear-gradient(to top, rgba(0,0,0,0.65) 0%, rgba(0,0,0,0.1) 50%, transparent 100%)'
                  }} />
                  <div style={{
                    position: 'relative', zIndex: 1, marginTop: 'auto',
                    padding: 24, display: 'flex', flexDirection: 'column', gap: 12
                  }}>
                    <span style={{ color: 'white', fontSize: '1.3rem', fontWeight: 700, lineHeight: 1.3 }}>
                      {cat.name}
                    </span>
                    {cat.description && (
                      <span style={{ color: 'rgba(255,255,255,0.8)', fontSize: '0.85rem', lineHeight: 1.5 }}>
                        {cat.description}
                      </span>
                    )}
                    <Button type="primary" size="small"
                      style={{ width: 'fit-content', borderRadius: 20, fontWeight: 600, marginTop: 4 }}>
                      Xem ngay <RightOutlined />
                    </Button>
                  </div>
                </div>
              )}

              {/* Grid sản phẩm */}
              <div style={{ flex: 1, minWidth: 0 }}>
                <Row gutter={[16, 16]}>
                  {categoryProducts[cat.id]?.slice(0, cat.imageUrl ? 8 : 8).map(p => (
                    <Col xs={12} sm={8} md={6} key={p.id}>
                      <ProductCard p={p} />
                    </Col>
                  ))}
                </Row>
              </div>
            </div>

            <div style={{ textAlign: 'center', marginTop: 32 }}>
              <Button size="large" onClick={() => navigate(`/products?category=${cat.id}`)}
                style={{ borderRadius: 25, height: 44, padding: '0 40px', fontWeight: 600, borderColor: '#6C5CE7', color: '#6C5CE7' }}>
                Xem tất cả {cat.name} <RightOutlined />
              </Button>
            </div>
          </div>
        </div>
      ))}

      {/* Features */}
      <div className="section" style={{ background: 'white' }}>
        <div className="container">
          <h2 className="section-title">Tại Sao Chọn Chúng Tôi?</h2>
          <p className="section-subtitle">Cam kết mang đến trải nghiệm mua sắm tốt nhất cho bạn</p>
          <Row gutter={[32, 32]}>
            {[
              { icon: <svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"><rect x="1" y="3" width="15" height="13" rx="2" /><polygon points="16 8 20 8 23 11 23 16 16 16 16 8" /><circle cx="5.5" cy="18.5" r="2.5" /><circle cx="18.5" cy="18.5" r="2.5" /></svg>, title: 'Miễn phí vận chuyển', desc: 'Đơn hàng trên 500,000₫' },
              { icon: <svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"><polyline points="1 4 1 10 7 10" /><polyline points="23 20 23 14 17 14" /><path d="M20.49 9A9 9 0 0 0 5.64 5.64L1 10m22 4l-4.64 4.36A9 9 0 0 1 3.51 15" /></svg>, title: 'Đổi trả dễ dàng', desc: 'Trong vòng 30 ngày' },
              { icon: <svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" /><path d="M9 12l2 2 4-4" /></svg>, title: 'Chất lượng cao cấp', desc: 'Sản phẩm chính hãng 100%' },
              { icon: <svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" /><path d="M13.73 21a2 2 0 0 1-3.46 0" /><path d="M2 8c0-3.31 2.69-6 6-6" /><path d="M22 8c0-3.31-2.69-6-6-6" /></svg>, title: 'Hỗ trợ 24/7', desc: 'Liên hệ bất cứ lúc nào' }
            ].map((f, i) => (
              <Col xs={12} md={6} key={i}>
                <div style={{ textAlign: 'center', padding: 20 }}>
                  <div style={{ fontSize: '2.5rem', marginBottom: 12 }}>{f.icon}</div>
                  <div style={{ fontWeight: 600, marginBottom: 4 }}>{f.title}</div>
                  <div style={{ color: '#636E72', fontSize: '0.85rem' }}>{f.desc}</div>
                </div>
              </Col>
            ))}
          </Row>
        </div>
      </div>
    </div>
  );
}
