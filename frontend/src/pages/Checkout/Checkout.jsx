import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button, message, Spin, Radio, Input, Divider, Result } from 'antd';
import { getCart } from '../../api/cartApi';
import { placeOrder } from '../../api/orderApi';
import { formatVND, formatSize } from '../../utils/helpers';
import { useAuth } from '../../context/AuthContext';
import API from '../../api/axiosClient';

export default function Checkout() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [cart, setCart] = useState(null);
  const [addresses, setAddresses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [placing, setPlacing] = useState(false);
  const [selectedAddress, setSelectedAddress] = useState(null);
  const [paymentMethod, setPaymentMethod] = useState('COD');
  const [note, setNote] = useState('');
  const [success, setSuccess] = useState(null);

  useEffect(() => {
    Promise.all([
      getCart().then(r => setCart(r.data.data)),
      API.get('/auth/me').then(() => {
        // Addresses fetched from user
      })
    ]).finally(() => setLoading(false));
    // For simplicity, use first address (id=1)
    setSelectedAddress(1);
  }, []);

  const shippingFee = cart?.totalAmount >= 500000 ? 0 : 30000;
  const total = (cart?.totalAmount || 0) + shippingFee;

  const handlePlaceOrder = async () => {
    if (!selectedAddress) { message.warning('Vui lòng chọn địa chỉ'); return; }
    setPlacing(true);
    try {
      const items = cart.items.map(i => ({ variantId: i.variantId, quantity: i.quantity }));
      const res = await placeOrder({ addressId: selectedAddress, note, paymentMethod, items });
      setSuccess(res.data.data);
    } catch (e) { message.error(e.response?.data?.message || 'Lỗi đặt hàng'); }
    finally { setPlacing(false); }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  if (success) {
    return (
      <div className="section">
        <div className="container" style={{ maxWidth: 600 }}>
          <Result status="success" title="Đặt hàng thành công! 🎉"
            subTitle={`Mã đơn hàng: ${success.orderCode}. Tổng thanh toán: ${formatVND(success.totalAmount)}`}
            extra={[
              <Button type="primary" key="orders" onClick={() => navigate('/orders')}>Xem đơn hàng</Button>,
              <Button key="shop" onClick={() => navigate('/shop')}>Tiếp tục mua sắm</Button>
            ]} />
        </div>
      </div>
    );
  }

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 800 }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>💳 Thanh Toán</h1>

        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>📍 Địa chỉ giao hàng</h3>
          <div style={{ padding: 12, background: '#f8f9fa', borderRadius: 8 }}>
            <strong>{user?.fullName}</strong> · {user?.phone || '0912345678'}<br/>
            <span style={{ color: '#636E72' }}>123 Lê Lợi, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh</span>
          </div>
        </div>

        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>📦 Sản phẩm</h3>
          {cart?.items?.map(item => (
            <div key={item.id} style={{ display: 'flex', gap: 12, alignItems: 'center', padding: '8px 0', borderBottom: '1px solid #f0f0f0' }}>
              <img src={item.imageUrl || 'https://via.placeholder.com/60'} alt="" style={{ width: 60, height: 60, borderRadius: 8, objectFit: 'cover' }} />
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 500 }}>{item.productName}</div>
                <div style={{ color: '#636E72', fontSize: '0.8rem' }}>{formatSize(item.size)} / {item.color} × {item.quantity}</div>
              </div>
              <div style={{ fontWeight: 600 }}>{formatVND(item.totalPrice)}</div>
            </div>
          ))}
        </div>

        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>💰 Phương thức thanh toán</h3>
          <Radio.Group value={paymentMethod} onChange={e => setPaymentMethod(e.target.value)}>
            <Radio.Button value="COD" style={{ borderRadius: 8, marginRight: 8 }}>🚚 Thanh toán khi nhận hàng</Radio.Button>
            <Radio.Button value="BANK_TRANSFER" style={{ borderRadius: 8 }}>🏦 Chuyển khoản</Radio.Button>
          </Radio.Group>
        </div>

        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>📝 Ghi chú</h3>
          <Input.TextArea rows={3} placeholder="Ghi chú cho đơn hàng (không bắt buộc)"
            value={note} onChange={e => setNote(e.target.value)} />
        </div>

        <div style={{ background: 'white', borderRadius: 12, padding: 24, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
            <span>Tạm tính</span><span>{formatVND(cart?.totalAmount)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
            <span>Phí vận chuyển</span>
            <span>{shippingFee === 0 ? <span style={{ color: '#00B894' }}>Miễn phí</span> : formatVND(shippingFee)}</span>
          </div>
          <Divider style={{ margin: '12px 0' }} />
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span style={{ fontSize: '1.1rem', fontWeight: 600 }}>Tổng thanh toán</span>
            <span style={{ fontSize: '1.5rem', fontWeight: 700, color: '#6C5CE7' }}>{formatVND(total)}</span>
          </div>
          <Button type="primary" size="large" block loading={placing} onClick={handlePlaceOrder}
            style={{ marginTop: 20, height: 50, borderRadius: 12, fontWeight: 600, fontSize: '1rem' }}>
            Đặt hàng
          </Button>
        </div>
      </div>
    </div>
  );
}
