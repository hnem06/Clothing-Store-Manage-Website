import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button, message, Spin, Empty } from 'antd';
import { HeartFilled, ShoppingCartOutlined, DeleteOutlined } from '@ant-design/icons';
import { getMyWishlist, removeFromWishlist } from '../../api/wishlistApi';
import { addToCart } from '../../api/cartApi';
import { formatVND, getImageUrl } from '../../utils/helpers';
import { useAuth } from '../../context/AuthContext';

export default function Wishlist() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchWishlist = () => {
    setLoading(true);
    getMyWishlist()
      .then(r => setItems(r.data.data || []))
      .catch(() => message.error('Không thể tải danh sách yêu thích'))
      .finally(() => setLoading(false));
  };

  useEffect(() => { fetchWishlist(); }, []);

  const handleRemove = async (productId) => {
    try {
      await removeFromWishlist(productId);
      message.success('Đã xóa khỏi yêu thích');
      setItems(prev => prev.filter(i => i.productId !== productId));
    } catch (e) { message.error('Lỗi'); }
  };

  const handleAddToCart = async (item) => {
    try {
      await addToCart({ variantId: item.productId, quantity: 1 });
      message.success('Đã thêm vào giỏ hàng');
    } catch (e) { message.error(e.response?.data?.message || 'Lỗi'); }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 1000 }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>
          <HeartFilled style={{ color: '#e17055', marginRight: 8 }} />
          Sản phẩm yêu thích
        </h1>

        {items.length === 0 ? (
          <Empty description="Chưa có sản phẩm yêu thích nào">
            <Button type="primary" onClick={() => navigate('/products')} style={{ borderRadius: 8 }}>
              Khám phá sản phẩm
            </Button>
          </Empty>
        ) : (
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(220px, 1fr))', gap: 20 }}>
            {items.map(item => (
              <div key={item.id} style={{ background: 'white', borderRadius: 12, overflow: 'hidden', boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
                <div style={{ aspectRatio: '3/4', overflow: 'hidden', cursor: 'pointer' }} onClick={() => navigate(`/product/${item.productSlug}`)}>
                  <img src={getImageUrl(item.imageUrl)} alt={item.productName}
                    style={{ width: '100%', height: '100%', objectFit: 'cover', transition: 'transform 0.3s' }}
                    onMouseEnter={e => e.target.style.transform = 'scale(1.05)'}
                    onMouseLeave={e => e.target.style.transform = 'scale(1)'}
                  />
                </div>
                <div style={{ padding: 12 }}>
                  <div style={{ fontWeight: 600, marginBottom: 4, cursor: 'pointer' }} onClick={() => navigate(`/product/${item.productSlug}`)}>
                    {item.productName}
                  </div>
                  <div style={{ color: '#000000', fontWeight: 700, marginBottom: 8 }}>
                    {item.salePrice ? (
                      <>
                        <span>{formatVND(item.salePrice)}</span>
                        <span style={{ textDecoration: 'line-through', color: '#b2bec3', marginLeft: 8, fontSize: '0.85rem' }}>{formatVND(item.basePrice)}</span>
                      </>
                    ) : formatVND(item.basePrice)}
                  </div>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <Button type="primary" size="small" icon={<ShoppingCartOutlined />} block onClick={() => handleAddToCart(item)}>
                      Thêm giỏ
                    </Button>
                    <Button size="small" danger icon={<DeleteOutlined />} onClick={() => handleRemove(item.productId)} />
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
