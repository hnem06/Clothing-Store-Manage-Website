import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button, InputNumber, Empty, Spin, message, Divider } from 'antd';
import { DeleteOutlined, ShoppingOutlined, CheckCircleOutlined } from '@ant-design/icons';
import { getCart, updateCartItem, removeCartItem } from '../../api/cartApi';
import { formatVND, formatSize, getImageUrl } from '../../utils/helpers';
import { useCart } from '../../context/CartContext';

export default function CartPage() {
  const [cart, setCart] = useState(null);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const { refreshCart } = useCart();

  const fetchCart = () => {
    setLoading(true);
    getCart().then(r => setCart(r.data.data)).finally(() => setLoading(false));
  };

  useEffect(() => { fetchCart(); }, []);

  const handleUpdate = async (id, qty) => {
    try { const r = await updateCartItem(id, qty); setCart(r.data.data); refreshCart(); }
    catch (e) { message.error('Lỗi cập nhật'); }
  };

  const handleRemove = async (id) => {
    try { await removeCartItem(id); fetchCart(); refreshCart(); message.success('Đã xóa'); }
    catch (e) { message.error('Lỗi'); }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 900 }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>Giỏ Hàng</h1>

        {!cart || cart.items?.length === 0 ? (
          <Empty description="Giỏ hàng trống">
            <Button type="primary" onClick={() => navigate('/products')}>Đi mua sắm</Button>
          </Empty>
        ) : (
          <>
            {cart.items.map(item => (
              <div className="cart-item" key={item.id}>
                <img src={getImageUrl(item.imageUrl) || 'https://via.placeholder.com/100'} alt={item.productName}
                  onClick={() => navigate(`/product/${item.productSlug}`)} style={{ cursor: 'pointer' }} />
                <div style={{ flex: 1 }}>
                  <div style={{ fontWeight: 600, marginBottom: 4, cursor: 'pointer' }}
                    onClick={() => navigate(`/product/${item.productSlug}`)}>{item.productName}</div>
                  <div style={{ color: '#636E72', fontSize: '0.85rem' }}>
                    {formatSize(item.size)} / {item.color}d
                  </div>
                  <div style={{ color: '#000000', fontWeight: 600, marginTop: 4 }}>{formatVND(item.unitPrice)}</div>
                </div>
                <InputNumber min={1} max={item.stockQuantity} value={item.quantity}
                  onChange={v => handleUpdate(item.id, v)} style={{ width: 80 }} />
                <div style={{ fontWeight: 700, color: '#2D3436', minWidth: 120, textAlign: 'right' }}>
                  {formatVND(item.totalPrice)}
                </div>
                <Button type="text" danger icon={<DeleteOutlined />} onClick={() => handleRemove(item.id)} />
              </div>
            ))}

            <div style={{ background: 'white', borderRadius: 12, padding: 24, marginTop: 20, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                <span style={{ fontSize: '1rem' }}>Tổng cộng ({cart.totalItems} sản phẩm)</span>
                <span style={{ fontSize: '1.5rem', fontWeight: 700, color: '#000000' }}>{formatVND(cart.totalAmount)}</span>
              </div>
              {cart.totalAmount >= 500000 ? (
                <div style={{ color: '#00B894', marginBottom: 12, fontWeight: 500 }}><CheckCircleOutlined /> Miễn phí giao hàng</div>
              ) : (
                <div style={{ marginBottom: 12 }}>
                  <div style={{ color: '#e17055', fontWeight: 500 }}>Phí giao hàng: 30.000₫</div>
                  <div style={{ color: '#636E72', fontSize: '0.85rem', marginTop: 4 }}>
                    Mua thêm <span style={{ color: '#000000', fontWeight: 600 }}>{formatVND(500000 - cart.totalAmount)}</span> để được miễn phí giao hàng!
                  </div>
                </div>
              )}
              <Button type="primary" size="large" block icon={<ShoppingOutlined />}
                onClick={() => navigate('/checkout')}
                style={{ height: 50, borderRadius: 12, fontWeight: 600, fontSize: '1rem' }}>
                Đặt hàng · {formatVND(cart.totalAmount)}
              </Button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
