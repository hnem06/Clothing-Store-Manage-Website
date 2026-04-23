import { useState, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Button, message, Spin, Tag, Modal, Result } from 'antd';
import {
  CheckCircleOutlined, CopyOutlined, SwapOutlined,
  CloseCircleOutlined, BankOutlined, ReloadOutlined
} from '@ant-design/icons';
import { getOrder, getBankInfo, changePaymentMethod, cancelOrder } from '../../api/orderApi';
import { formatVND } from '../../utils/helpers';

const POLL_INTERVAL = 5000; // 5 seconds

export default function PaymentWaiting() {
  const { orderId } = useParams();
  const navigate = useNavigate();
  const [bankInfo, setBankInfo] = useState(null);
  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);
  const [paid, setPaid] = useState(false);
  const [changingMethod, setChangingMethod] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const pollRef = useRef(null);

  const fetchData = async () => {
    try {
      const [orderRes, bankRes] = await Promise.all([
        getOrder(orderId),
        getBankInfo(orderId)
      ]);
      const orderData = orderRes.data.data;
      setOrder(orderData);
      setBankInfo(bankRes.data.data);

      if (orderData.payment?.status === 'COMPLETED' || orderData.status !== 'PENDING_PAYMENT') {
        setPaid(true);
        if (pollRef.current) clearInterval(pollRef.current);
      }
    } catch (e) {
      message.error('Không thể tải thông tin thanh toán');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
    pollRef.current = setInterval(async () => {
      try {
        const res = await getOrder(orderId);
        const data = res.data.data;
        setOrder(data);
        if (data.payment?.status === 'COMPLETED' || data.status !== 'PENDING_PAYMENT') {
          setPaid(true);
          clearInterval(pollRef.current);
        }
      } catch { /* ignore */ }
    }, POLL_INTERVAL);

    return () => {
      if (pollRef.current) clearInterval(pollRef.current);
    };
  }, [orderId]);

  const copyToClipboard = (text, label) => {
    navigator.clipboard.writeText(text);
    message.success(`Đã sao chép ${label}`);
  };

  const handleChangeToCOD = () => {
    Modal.confirm({
      title: '🔄 Đổi phương thức thanh toán',
      content: 'Đổi sang thanh toán khi nhận hàng (COD)? Đơn hàng sẽ chuyển sang trạng thái chờ xác nhận.',
      okText: 'Đổi sang COD',
      cancelText: 'Giữ chuyển khoản',
      onOk: async () => {
        setChangingMethod(true);
        try {
          await changePaymentMethod(orderId, 'COD');
          message.success('Đã đổi sang thanh toán khi nhận hàng');
          navigate('/orders');
        } catch (e) {
          message.error(e.response?.data?.message || 'Lỗi đổi phương thức');
        } finally {
          setChangingMethod(false);
        }
      }
    });
  };

  const handleCancel = () => {
    Modal.confirm({
      title: '❌ Hủy đơn hàng',
      content: 'Bạn có chắc chắn muốn hủy đơn hàng này?',
      okText: 'Xác nhận hủy',
      okButtonProps: { danger: true },
      cancelText: 'Giữ lại',
      onOk: async () => {
        setCancelling(true);
        try {
          await cancelOrder(orderId, 'Khách hàng hủy đơn chờ thanh toán');
          message.success('Đã hủy đơn hàng');
          navigate('/orders');
        } catch (e) {
          message.error(e.response?.data?.message || 'Lỗi hủy đơn');
        } finally {
          setCancelling(false);
        }
      }
    });
  };

  if (loading) {
    return (
      <div style={{ textAlign: 'center', padding: 100 }}>
        <Spin size="large" />
        <p style={{ marginTop: 16, color: '#636E72' }}>Đang tải thông tin thanh toán...</p>
      </div>
    );
  }

  if (paid) {
    return (
      <div className="section">
        <div className="container" style={{ maxWidth: 600 }}>
          <Result
            status="success"
            title="Thanh toán thành công! 🎉"
            subTitle={`Đơn hàng ${order?.orderCode} đã được xác nhận thanh toán.`}
            extra={[
              <Button type="primary" key="orders" onClick={() => navigate('/orders')}>
                Xem đơn hàng
              </Button>,
              <Button key="shop" onClick={() => navigate('/shop')}>
                Tiếp tục mua sắm
              </Button>
            ]}
          />
        </div>
      </div>
    );
  }

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 600 }}>

        {/* Header */}
        <div style={{ textAlign: 'center', marginBottom: 32 }}>
          <BankOutlined style={{ fontSize: 48, color: '#6C5CE7', marginBottom: 12 }} />
          <h1 style={{ fontSize: '1.6rem', fontWeight: 700, margin: 0 }}>Chờ thanh toán chuyển khoản</h1>
          <p style={{ color: '#636E72', marginTop: 8 }}>
            Vui lòng chuyển khoản theo thông tin bên dưới
          </p>
          <Tag color="orange" style={{ fontSize: '0.85rem', padding: '4px 12px', marginTop: 4 }}>
            <ReloadOutlined spin /> Đang chờ xác nhận thanh toán...
          </Tag>
        </div>

        {/* QR Code */}
        {bankInfo?.qrUrl && (
          <div style={{
            background: 'white', borderRadius: 16, padding: 24, marginBottom: 20,
            boxShadow: '0 4px 20px rgba(108,92,231,0.12)', textAlign: 'center'
          }}>
            <img
              src={bankInfo.qrUrl}
              alt="QR Chuyển khoản"
              style={{
                maxWidth: 280, width: '100%', borderRadius: 12,
                border: '2px solid #f0f0f0'
              }}
            />
            <p style={{ color: '#636E72', fontSize: '0.85rem', marginTop: 12 }}>
              Quét mã QR bằng app ngân hàng để chuyển khoản nhanh
            </p>
          </div>
        )}

        {/* Bank Info */}
        <div style={{
          background: 'white', borderRadius: 16, padding: 24, marginBottom: 20,
          boxShadow: '0 2px 12px rgba(0,0,0,0.06)'
        }}>
          <h3 style={{ margin: '0 0 16px', fontSize: '1rem' }}>📋 Thông tin chuyển khoản</h3>

          {[
            { label: 'Ngân hàng', value: bankInfo?.bankName },
            { label: 'Số tài khoản', value: bankInfo?.accountNumber, copyable: true },
            { label: 'Chủ tài khoản', value: bankInfo?.accountName },
            { label: 'Số tiền', value: formatVND(bankInfo?.amount), raw: bankInfo?.amount, copyable: true },
            { label: 'Nội dung CK', value: bankInfo?.content, copyable: true, highlight: true },
          ].map((item, idx) => (
            <div key={idx} style={{
              display: 'flex', justifyContent: 'space-between', alignItems: 'center',
              padding: '10px 0', borderBottom: idx < 4 ? '1px solid #f5f5f5' : 'none'
            }}>
              <span style={{ color: '#636E72', fontSize: '0.9rem' }}>{item.label}</span>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <span style={{
                  fontWeight: item.highlight ? 700 : 600,
                  fontSize: item.highlight ? '1.05rem' : '0.95rem',
                  color: item.highlight ? '#6C5CE7' : '#2D3436',
                  fontFamily: item.copyable ? 'monospace' : 'inherit'
                }}>
                  {item.value}
                </span>
                {item.copyable && (
                  <Button
                    type="text" size="small"
                    icon={<CopyOutlined />}
                    onClick={() => copyToClipboard(
                      item.raw != null ? String(item.raw) : item.value,
                      item.label
                    )}
                    style={{ color: '#6C5CE7' }}
                  />
                )}
              </div>
            </div>
          ))}
        </div>

        {/* Warning */}
        <div style={{
          background: '#FFF8E1', borderRadius: 12, padding: '14px 18px', marginBottom: 20,
          border: '1px solid #FFE082', fontSize: '0.85rem', color: '#F57F17', lineHeight: 1.6
        }}>
          ⚠️ <strong>Lưu ý quan trọng:</strong> Nội dung chuyển khoản <strong>phải đúng</strong> mã đơn hàng{' '}
          <strong style={{ color: '#6C5CE7' }}>{bankInfo?.content}</strong> để hệ thống tự động xác nhận.
        </div>

        {/* Actions */}
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
          <Button
            icon={<SwapOutlined />}
            onClick={handleChangeToCOD}
            loading={changingMethod}
            style={{ flex: 1, height: 44, borderRadius: 10, fontWeight: 500 }}
          >
            Đổi sang COD
          </Button>
          <Button
            danger
            icon={<CloseCircleOutlined />}
            onClick={handleCancel}
            loading={cancelling}
            style={{ flex: 1, height: 44, borderRadius: 10, fontWeight: 500 }}
          >
            Hủy đơn hàng
          </Button>
        </div>

        <div style={{ textAlign: 'center', marginTop: 20 }}>
          <Button type="link" onClick={() => navigate('/orders')}>
            ← Quay lại đơn hàng
          </Button>
        </div>

      </div>
    </div>
  );
}
