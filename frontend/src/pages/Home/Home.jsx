import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Row, Col, Button, Spin, Tag } from 'antd';
import { RightOutlined, FireOutlined, ThunderboltOutlined } from '@ant-design/icons';
import { getFeaturedProducts } from '../../api/productApi';
import { getCategories } from '../../api/categoryApi';
import { formatVND, getImageUrl } from '../../utils/helpers';

const categoryIcons = { 'Áo': '👔', 'Quần': '👖', 'Phụ kiện': '🎒' };

export default function Home() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    Promise.all([
      getFeaturedProducts().then(r => setProducts(r.data.data)),
      getCategories().then(r => setCategories(r.data.data))
    ]).finally(() => setLoading(false));
  }, []);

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
            onClick={() => navigate('/shop')}
            style={{ marginTop: 28, height: 50, padding: '0 40px', fontSize: '1rem', borderRadius: 25, background: 'white', color: '#6C5CE7', border: 'none', fontWeight: 600 }}>
            Mua sắm ngay
          </Button>
        </div>
      </div>

      {/* Categories */}
      <div className="section">
        <div className="container">
          <h2 className="section-title">Danh Mục Sản Phẩm</h2>
          <Row gutter={[24, 24]} justify="center">
            {categories.map(cat => (
              <Col xs={24} sm={8} md={8} key={cat.id}>
                <div className="category-card" onClick={() => navigate(`/shop?category=${cat.id}`)}>
                  <div className="icon">{categoryIcons[cat.name] || '🏷️'}</div>
                  <div className="label">{cat.name}</div>
                  <div style={{ color: '#636E72', fontSize: '0.85rem', marginTop: 4 }}>
                    {cat.children?.length || 0} danh mục con
                  </div>
                </div>
              </Col>
            ))}
          </Row>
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
          )}
          <div style={{ textAlign: 'center', marginTop: 40 }}>
            <Button type="primary" size="large" onClick={() => navigate('/shop')}
              style={{ borderRadius: 25, height: 48, padding: '0 48px', fontWeight: 600 }}>
              Xem tất cả sản phẩm <RightOutlined />
            </Button>
          </div>
        </div>
      </div>

      {/* Features */}
      <div className="section">
        <div className="container">
          <Row gutter={[32, 32]}>
            {[
              { icon: '🚚', title: 'Miễn phí vận chuyển', desc: 'Đơn hàng trên 500,000₫' },
              { icon: '🔄', title: 'Đổi trả dễ dàng', desc: 'Trong vòng 30 ngày' },
              { icon: '💎', title: 'Chất lượng cao cấp', desc: 'Sản phẩm chính hãng 100%' },
              { icon: '📞', title: 'Hỗ trợ 24/7', desc: 'Liên hệ bất cứ lúc nào' }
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
