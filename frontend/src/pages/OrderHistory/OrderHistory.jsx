import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Tag, Spin, Empty, Button, message, Modal, Radio, Input, Space, Rate } from 'antd';
import { DollarOutlined, SwapOutlined, WalletOutlined, StarOutlined } from '@ant-design/icons';
import { getMyOrders, cancelOrder, changePaymentMethod } from '../../api/orderApi';
import { createReview } from '../../api/reviewApi';
import { formatVND, formatSize, getStatusColor, getStatusText, getPaymentMethodText, getImageUrl } from '../../utils/helpers';
import { useAuth } from '../../context/AuthContext';

const CANCEL_REASONS = [
  'Tôi muốn cập nhật địa chỉ giao hàng',
  'Tôi không còn nhu cầu mua nữa',
  'Tôi đã tìm được sản phẩm khác giá tốt hơn',
  'Tôi đặt nhầm sản phẩm / size / màu',
  'Thời gian giao hàng quá lâu',
  'Khác',
];

export default function OrderHistory() {
  const navigate = useNavigate();
  const { user, refreshUser } = useAuth();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [cancelModal, setCancelModal] = useState({ open: false, orderId: null, orderCode: '' });
  const [selectedReason, setSelectedReason] = useState('');
  const [customReason, setCustomReason] = useState('');
  const [cancelling, setCancelling] = useState(false);
  const [changingMethod, setChangingMethod] = useState(null);

  // Review state
  const [reviewModal, setReviewModal] = useState({ open: false, productId: null, productName: '' });
  const [reviewRating, setReviewRating] = useState(5);
  const [reviewComment, setReviewComment] = useState('');
  const [submittingReview, setSubmittingReview] = useState(false);

  const fetchOrders = () => {
    setLoading(true);
    getMyOrders().then(r => setOrders(r.data.data)).finally(() => setLoading(false));
  };

  useEffect(() => { fetchOrders(); }, []);

  const openCancelModal = (id, orderCode) => {
    setSelectedReason('');
    setCustomReason('');
    setCancelModal({ open: true, orderId: id, orderCode });
  };

  const handleConfirmCancel = async () => {
    const reason = selectedReason === 'Khác' ? customReason.trim() : selectedReason;
    if (!reason) {
      message.warning('Vui lòng chọn hoặc nhập lý do hủy đơn');
      return;
    }
    if (selectedReason === 'Khác' && !customReason.trim()) {
      message.warning('Vui lòng nhập lý do cụ thể');
      return;
    }
    setCancelling(true);
    try {
      const res = await cancelOrder(cancelModal.orderId, reason);
      const refundAmount = res.data?.data?.refundAmount;
      if (refundAmount && refundAmount > 0) {
        message.success(`Đã hủy đơn hàng và hoàn ${formatVND(refundAmount)} vào số dư`, 5);
        refreshUser();
      } else {
        message.success('Đã hủy đơn hàng thành công');
      }
      setCancelModal({ open: false, orderId: null, orderCode: '' });
      fetchOrders();
    } catch (e) {
      message.error(e.response?.data?.message || 'Lỗi khi hủy đơn');
    } finally {
      setCancelling(false);
    }
  };

  const handleChangeToCOD = (orderId) => {
    Modal.confirm({
      title: 'Đổi phương thức thanh toán',
      content: 'Đổi sang thanh toán khi nhận hàng (COD)?',
      okText: 'Đổi sang COD',
      cancelText: 'Giữ nguyên',
      onOk: async () => {
        setChangingMethod(orderId);
        try {
          await changePaymentMethod(orderId, 'COD');
          message.success('Đã đổi sang thanh toán khi nhận hàng');
          fetchOrders();
        } catch (e) {
          message.error(e.response?.data?.message || 'Lỗi đổi phương thức');
        } finally {
          setChangingMethod(null);
        }
      }
    });
  };

  const handleChangeToBalance = (order, orderId) => {
    if (!user?.balance || user.balance < order.totalAmount) {
      message.warning('Số dư tài khoản không đủ để thanh toán đơn hàng này');
      return;
    }
    Modal.confirm({
      title: 'Thanh toán bằng số dư',
      content: `Thanh toán ${formatVND(order.totalAmount)} từ số dư tài khoản?`,
      okText: 'Thanh toán ngay',
      cancelText: 'Hủy',
      onOk: async () => {
        setChangingMethod(orderId);
        try {
          await changePaymentMethod(orderId, 'BALANCE');
          message.success('Thanh toán thành công bằng số dư');
          refreshUser();
          fetchOrders();
        } catch (e) {
          message.error(e.response?.data?.message || 'Lỗi thanh toán');
        } finally {
          setChangingMethod(null);
        }
      }
    });
  };

  // Review handlers
  const openReviewModal = (productId, productName) => {
    setReviewRating(5);
    setReviewComment('');
    setReviewModal({ open: true, productId, productName });
  };

  const handleSubmitReview = async () => {
    if (!reviewComment.trim()) { message.warning('Vui lòng nhập nội dung đánh giá'); return; }
    setSubmittingReview(true);
    try {
      await createReview(reviewModal.productId, { rating: reviewRating, comment: reviewComment.trim() });
      message.success('Đánh giá đã được gửi, chờ phê duyệt');
      setReviewModal({ open: false, productId: null, productName: '' });
    } catch (e) {
      message.error(e.response?.data?.message || 'Không thể gửi đánh giá');
    } finally {
      setSubmittingReview(false);
    }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 900 }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>Đơn Hàng Của Tôi</h1>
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
                <div key={item.id} style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '8px 0', borderBottom: '1px solid #f5f5f5' }}>
                  {item.imageUrl && (
                    <img
                      src={getImageUrl(item.imageUrl)}
                      alt=""
                      style={{ width: 48, height: 48, borderRadius: 8, objectFit: 'cover', cursor: 'pointer' }}
                      onClick={() => item.productSlug && navigate(`/product/${item.productSlug}`)}
                    />
                  )}
                  <div style={{ flex: 1 }}>
                    <span
                      style={{ fontWeight: 500, cursor: item.productSlug ? 'pointer' : 'default' }}
                      onClick={() => item.productSlug && navigate(`/product/${item.productSlug}`)}
                    >{item.productName}</span>
                    <div style={{ color: '#636E72', fontSize: '0.8rem' }}>{formatSize(item.size)} / {item.color} × {item.quantity}</div>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <div style={{ fontWeight: 600 }}>{formatVND(item.totalPrice)}</div>
                    {order.status === 'DELIVERED' && item.productId && (
                      <Button
                        type="link"
                        size="small"
                        icon={<StarOutlined />}
                        onClick={() => openReviewModal(item.productId, item.productName)}
                        style={{ padding: 0, fontSize: '0.8rem', color: '#faad14', fontWeight: 500 }}
                      >
                        Đánh giá
                      </Button>
                    )}
                  </div>
                </div>
              ))}

              {order.status === 'CANCELLED' && order.cancelReason && (
                <div style={{ marginTop: 12, padding: '8px 12px', background: '#FFF3CD', borderRadius: 8, fontSize: '0.85rem', color: '#856404' }}>
                  <strong>Lý do hủy:</strong> {order.cancelReason}
                </div>
              )}

              {/* Refund notification */}
              {order.status === 'CANCELLED' && order.refundAmount > 0 && (
                <div style={{
                  marginTop: 8, padding: '8px 12px', background: '#E8F5E9', borderRadius: 8,
                  fontSize: '0.85rem', color: '#2E7D32', border: '1px solid #A5D6A7',
                  display: 'flex', alignItems: 'center', gap: 8
                }}>
                  <WalletOutlined style={{ fontSize: 16 }} />
                  <span><strong>Đã hoàn tiền:</strong> {formatVND(order.refundAmount)} vào số dư tài khoản</span>
                </div>
              )}

              {/* Pending Payment Alert */}
              {order.status === 'PENDING_PAYMENT' && (
                <div style={{
                  marginTop: 12, padding: '10px 14px', background: '#FFF3E0', borderRadius: 8,
                  border: '1px solid #FFB74D', fontSize: '0.85rem', color: '#E65100',
                  display: 'flex', alignItems: 'center', gap: 8
                }}>
                  <DollarOutlined style={{ fontSize: 16 }} />
                  <span>Đơn hàng đang chờ thanh toán chuyển khoản. Vui lòng thanh toán để đơn được xử lý.</span>
                </div>
              )}

              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 16 }}>
                <div style={{ color: '#636E72', fontSize: '0.85rem' }}>
                  {order.payment && `Thanh toán: ${getPaymentMethodText(order.payment.method)}`}
                  {order.payment?.status === 'COMPLETED' && (
                    <Tag color="green" style={{ marginLeft: 8, fontSize: '0.75rem' }}>Đã TT</Tag>
                  )}
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
                  <span style={{ fontSize: '1.2rem', fontWeight: 700, color: '#6C5CE7' }}>{formatVND(order.totalAmount)}</span>

                  {/* PENDING_PAYMENT actions */}
                  {order.status === 'PENDING_PAYMENT' && (
                    <>
                      <Button
                        type="primary" size="small"
                        icon={<DollarOutlined />}
                        onClick={() => navigate(`/payment/${order.id}`)}
                        style={{
                          background: 'linear-gradient(135deg, #6C5CE7, #A29BFE)',
                          border: 'none', borderRadius: 6, fontWeight: 500
                        }}
                      >
                        Thanh toán
                      </Button>
                      <Button
                        size="small"
                        icon={<WalletOutlined />}
                        onClick={() => handleChangeToBalance(order, order.id)}
                        loading={changingMethod === order.id}
                        style={{ borderRadius: 6, color: '#00cec9', borderColor: '#00cec9' }}
                        disabled={!user?.balance || user.balance < order.totalAmount}
                      >
                        Số dư
                      </Button>
                      <Button
                        size="small"
                        icon={<SwapOutlined />}
                        onClick={() => handleChangeToCOD(order.id)}
                        loading={changingMethod === order.id}
                        style={{ borderRadius: 6 }}
                      >
                        Đổi COD
                      </Button>
                      <Button danger size="small" onClick={() => openCancelModal(order.id, order.orderCode)}
                        style={{ borderRadius: 6 }}>
                        Hủy
                      </Button>
                    </>
                  )}

                  {/* PENDING actions */}
                  {order.status === 'PENDING' && (
                    <Button danger size="small" onClick={() => openCancelModal(order.id, order.orderCode)}
                      style={{ borderRadius: 6 }}>
                      Hủy đơn
                    </Button>
                  )}
                </div>
              </div>
            </div>
          ))
        )}
      </div>

      <Modal
        title={`Hủy đơn hàng ${cancelModal.orderCode}`}
        open={cancelModal.open}
        onCancel={() => setCancelModal({ open: false, orderId: null, orderCode: '' })}
        onOk={handleConfirmCancel}
        okText="Xác nhận hủy"
        cancelText="Giữ lại đơn"
        okButtonProps={{ danger: true, loading: cancelling }}
        width={480}
      >
        <p style={{ color: '#636E72', marginBottom: 16 }}>Vui lòng cho chúng tôi biết lý do bạn muốn hủy đơn:</p>
        <Radio.Group
          value={selectedReason}
          onChange={e => { setSelectedReason(e.target.value); setCustomReason(''); }}
          style={{ display: 'flex', flexDirection: 'column', gap: 10 }}
        >
          {CANCEL_REASONS.map(r => (
            <Radio key={r} value={r} style={{ fontSize: '0.95rem' }}>{r}</Radio>
          ))}
        </Radio.Group>
        {selectedReason === 'Khác' && (
          <Input.TextArea
            style={{ marginTop: 12 }}
            rows={3}
            placeholder="Nhập lý do cụ thể..."
            value={customReason}
            onChange={e => setCustomReason(e.target.value)}
            maxLength={200}
            showCount
            autoFocus
          />
        )}
      </Modal>

      {/* Review Modal */}
      <Modal
        title={<span><StarOutlined style={{ color: '#faad14', marginRight: 8 }} />Đánh giá: {reviewModal.productName}</span>}
        open={reviewModal.open}
        onCancel={() => setReviewModal({ open: false, productId: null, productName: '' })}
        onOk={handleSubmitReview}
        okText="Gửi đánh giá"
        cancelText="Hủy"
        confirmLoading={submittingReview}
        width={480}
      >
        <div style={{ padding: '16px 0' }}>
          <div style={{ marginBottom: 16 }}>
            <div style={{ fontWeight: 600, marginBottom: 8 }}>Đánh giá của bạn</div>
            <Rate value={reviewRating} onChange={setReviewRating} style={{ fontSize: 28 }} />
            <span style={{ marginLeft: 12, color: '#636E72' }}>
              {reviewRating === 5 ? 'Tuyệt vời' : reviewRating === 4 ? 'Tốt' : reviewRating === 3 ? 'Bình thường' : reviewRating === 2 ? 'Không hài lòng' : 'Rất tệ'}
            </span>
          </div>
          <div>
            <div style={{ fontWeight: 600, marginBottom: 8 }}>Nội dung đánh giá</div>
            <Input.TextArea
              rows={4}
              placeholder="Chia sẻ trải nghiệm của bạn về sản phẩm này..."
              value={reviewComment}
              onChange={e => setReviewComment(e.target.value)}
              maxLength={500}
              showCount
            />
          </div>
        </div>
      </Modal>
    </div>
  );
}

