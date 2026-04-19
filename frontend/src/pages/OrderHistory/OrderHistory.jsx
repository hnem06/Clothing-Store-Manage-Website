import { useState, useEffect } from 'react';
import { Tag, Spin, Empty, Button, message, Timeline } from 'antd';
import { getMyOrders, cancelOrder } from '../../api/orderApi';
import { formatVND, getStatusColor, getStatusText } from '../../utils/helpers';

export default function OrderHistory() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchOrders = () => {
    setLoading(true);
    getMyOrders().then(r => setOrders(r.data.data)).finally(() => setLoading(false));
  };

  useEffect(() => { fetchOrders(); }, []);

  const handleCancel = async (id) => {
    try {
      await cancelOrder(id);
      message.success('Đã hủy đơn hàng');
      fetchOrders();
    } catch (e) { message.error(e.response?.data?.message || 'Lỗi'); }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 900 }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>📋 Đơn Hàng Của Tôi</h1>
        {orders.length === 0 ? (
          <Empty description="Chưa có đơn hàng nào" />
        ) : (
          orders.map(order => (
            <div key={order.id} style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
                <div>
                  <span style={{ fontWeight: 700, fontSize: '1.1rem' }}>{order.orderCode}</span>
                  <span style={{ color: '#636E72', marginLeft: 12, fontSize: '0.85rem' }}>
                    {new Date(order.createdAt).toLocaleDateString('vi-VN')}
                  </span>
                </div>
                <Tag color={getStatusColor(order.status)} style={{ fontSize: '0.85rem', padding: '2px 12px' }}>
                  {getStatusText(order.status)}
                </Tag>
              </div>

              {order.items?.map(item => (
                <div key={item.id} style={{ display: 'flex', justifyContent: 'space-between', padding: '8px 0', borderBottom: '1px solid #f5f5f5' }}>
                  <div>
                    <span style={{ fontWeight: 500 }}>{item.productName}</span>
                    <span style={{ color: '#636E72', marginLeft: 8 }}>{item.size} / {item.color} × {item.quantity}</span>
                  </div>
                  <span style={{ fontWeight: 600 }}>{formatVND(item.totalPrice)}</span>
                </div>
              ))}

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 16 }}>
                <div style={{ color: '#636E72', fontSize: '0.85rem' }}>
                  {order.payment && `Thanh toán: ${order.payment.method === 'COD' ? 'Khi nhận hàng' : 'Chuyển khoản'}`}
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <span style={{ fontSize: '1.2rem', fontWeight: 700, color: '#6C5CE7' }}>{formatVND(order.totalAmount)}</span>
                  {order.status === 'PENDING' && (
                    <Button danger size="small" onClick={() => handleCancel(order.id)}>Hủy đơn</Button>
                  )}
                </div>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
