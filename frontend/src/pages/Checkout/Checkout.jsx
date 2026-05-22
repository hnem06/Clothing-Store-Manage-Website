import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button, message, Spin, Radio, Input, Divider, Result, Form, Modal, Tag, Select, Space } from 'antd';
import { PlusOutlined, EnvironmentOutlined } from '@ant-design/icons';
import { getCart } from '../../api/cartApi';
import { placeOrder } from '../../api/orderApi';
import { getMyAddresses, createAddress } from '../../api/addressApi';
import { validatePromotion } from '../../api/promotionApi';
import { formatVND, formatSize, getImageUrl } from '../../utils/helpers';
import { useAuth } from '../../context/AuthContext';
import { useCart } from '../../context/CartContext';

const PROVINCE_API = 'https://provinces.open-api.vn/api/v2';

export default function Checkout() {
  const { user, refreshUser } = useAuth();
  const { refreshCart } = useCart();
  const navigate = useNavigate();
  const [cart, setCart] = useState(null);
  const [addresses, setAddresses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [placing, setPlacing] = useState(false);
  const [selectedAddressId, setSelectedAddressId] = useState(null);
  const [paymentMethod, setPaymentMethod] = useState('COD');
  const [note, setNote] = useState('');
  const [promoCode, setPromoCode] = useState('');
  const [promoLoading, setPromoLoading] = useState(false);
  const [promoResult, setPromoResult] = useState(null);
  const [discountAmount, setDiscountAmount] = useState(0);
  const [success, setSuccess] = useState(null);
  const [addModal, setAddModal] = useState(false);
  const [addingAddr, setAddingAddr] = useState(false);
  const [form] = Form.useForm();

  // Tỉnh/Xã (API v2 không có cấp Quận/Huyện)
  const [provinces, setProvinces] = useState([]);
  const [wards, setWards] = useState([]);
  const [loadingWards, setLoadingWards] = useState(false);
  const [selectedProvCode, setSelectedProvCode] = useState(null);
  const [selectedNames, setSelectedNames] = useState({ province: '', ward: '' });


  // Tải tỉnh khi mở modal
  const loadProvinces = useCallback(async () => {
    if (provinces.length > 0) return;
    try {
      const res = await fetch(`${PROVINCE_API}/`);
      const data = await res.json();
      setProvinces(data.map(p => ({ value: p.code, label: p.name })));
    } catch { message.error('Không tải được danh sách tỉnh thành'); }
  }, [provinces.length]);

  const handleProvinceChange = async (code, option) => {
    setSelectedProvCode(code);
    setSelectedNames({ province: option.label, ward: '' });
    setWards([]);
    form.setFieldsValue({ ward: undefined });
    setLoadingWards(true);
    try {
      const res = await fetch(`${PROVINCE_API}/p/${code}?depth=2`);
      const data = await res.json();
      // API v2: wards nằm trực tiếp trong province
      setWards((data.wards || []).map(w => ({ value: w.code, label: w.name })));
    } finally { setLoadingWards(false); }
  };

  const handleWardChange = (_, option) => {
    setSelectedNames(prev => ({ ...prev, ward: option.label }));
  };


  const fetchData = async () => {
    setLoading(true);
    try {
      const [cartRes, addrRes] = await Promise.all([getCart(), getMyAddresses()]);
      setCart(cartRes.data.data);
      const addrs = addrRes.data.data || [];
      setAddresses(addrs);
      const def = addrs.find(a => a.isDefault) || addrs[0] || null;
      setSelectedAddressId(def?.id || null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { fetchData(); }, []);

  const handleAddAddress = async (values) => {
    const wardValue = selectedNames.ward;
    if (!selectedNames.province || !wardValue) {
      message.warning('Vui lòng chọn tỉnh và phường/xã');
      return;
    }
    setAddingAddr(true);
    try {
      await createAddress({
        receiverName: values.receiverName,
        phone: values.phone,
        province: selectedNames.province,
        district: selectedNames.province, // v2: không có cấp quận, dùng tỉnh làm placeholder
        ward: wardValue,
        streetAddress: values.streetAddress,
      });
      message.success('Đã thêm địa chỉ mới');
      setAddModal(false);
      form.resetFields();
      setSelectedNames({ province: '', ward: '' });
      setSelectedProvCode(null);
      setWards([]);
      const res = await getMyAddresses();
      const addrs = res.data.data || [];
      setAddresses(addrs);
      const def = addrs.find(a => a.isDefault) || addrs[0];
      setSelectedAddressId(def?.id || null);
    } catch (e) {
      message.error(e.response?.data?.message || 'Không thể thêm địa chỉ');
    } finally {
      setAddingAddr(false);
    }
  };

  const shippingFee = cart?.totalAmount >= 500000 ? 0 : 30000;
  const subtotal = cart?.totalAmount || 0;
  const discount = promoResult?.valid ? (promoResult?.discountAmount || 0) : 0;
  const total = subtotal + shippingFee - discount;

  const handleValidatePromo = async () => {
    if (!promoCode.trim()) return;
    setPromoLoading(true);
    try {
      const res = await validatePromotion(promoCode, subtotal);
      const data = res.data.data;
      setPromoResult(data);
      if (data.valid) {
        setDiscountAmount(data.discountAmount);
        message.success(`Áp dụng mã ${data.code} thành công! Giảm ${formatVND(data.discountAmount)}`);
      } else {
        setDiscountAmount(0);
        message.error(data.message);
      }
    } catch (e) {
      message.error('Không thể kiểm tra mã khuyến mãi');
      setPromoResult(null);
      setDiscountAmount(0);
    } finally {
      setPromoLoading(false);
    }
  };

  const handlePlaceOrder = async () => {
    if (!selectedAddressId) { message.warning('Vui lòng chọn địa chỉ giao hàng'); return; }
    setPlacing(true);
    try {
      const items = cart.items.map(i => ({ variantId: i.variantId, quantity: i.quantity }));
      const res = await placeOrder({ addressId: selectedAddressId, note, promotionCode: promoCode.trim() || undefined, paymentMethod, items });
      const orderData = res.data.data;
      if (paymentMethod === 'BALANCE') {
        refreshUser();
      }
      if (paymentMethod === 'BANK_TRANSFER') {
        // Navigate to payment waiting page for bank transfer
        navigate(`/payment/${orderData.id}`);
      } else {
        setSuccess(orderData);
      }
      refreshCart();
    } catch (e) {
      message.error(e.response?.data?.message || 'Lỗi đặt hàng');
    } finally {
      setPlacing(false);
    }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;

  if (success) {
    return (
      <div className="section">
        <div className="container" style={{ maxWidth: 600 }}>
          <Result status="success" title="Đặt hàng thành công! "
            subTitle={`Mã đơn hàng: ${success.orderCode}. Tổng thanh toán: ${formatVND(success.totalAmount)}`}
            extra={[
              <Button type="primary" key="orders" onClick={() => navigate('/orders')}>Xem đơn hàng</Button>,
              <Button key="shop" onClick={() => navigate('/products')}>Tiếp tục mua sắm</Button>
            ]} />
        </div>
      </div>
    );
  }

  return (
    <div className="section">
      <div className="container" style={{ maxWidth: 800 }}>
        <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 24 }}>Thanh Toán</h1>

        {/* ĐỊA CHỈ GIAO HÀNG */}
        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
            <h3 style={{ margin: 0 }}><EnvironmentOutlined /> Địa chỉ giao hàng</h3>
            <Button icon={<PlusOutlined />} onClick={() => setAddModal(true)} size="small">
              Thêm địa chỉ
            </Button>
          </div>

          {addresses.length === 0 ? (
            <div style={{ textAlign: 'center', padding: '24px 0', color: '#636E72' }}>
              <EnvironmentOutlined style={{ fontSize: 32, marginBottom: 8, display: 'block', color: '#ccc' }} />
              <p style={{ marginBottom: 12 }}>Bạn chưa có địa chỉ giao hàng nào.</p>
              <Button type="primary" icon={<PlusOutlined />} onClick={() => setAddModal(true)}>
                Thêm địa chỉ ngay
              </Button>
            </div>
          ) : (
            <Radio.Group
              value={selectedAddressId}
              onChange={e => setSelectedAddressId(e.target.value)}
              style={{ display: 'flex', flexDirection: 'column', gap: 10, width: '100%' }}
            >
              {addresses.map(addr => (
                <Radio key={addr.id} value={addr.id}
                  style={{
                    padding: '12px 16px',
                    border: `2px solid ${selectedAddressId === addr.id ? '#000000' : '#f0f0f0'}`,
                    borderRadius: 10, transition: 'border-color 0.2s', width: '100%', marginRight: 0
                  }}>
                  <div style={{ display: 'inline-block', verticalAlign: 'middle', marginLeft: 8 }}>
                    <div style={{ fontWeight: 600 }}>
                      {addr.receiverName} · {addr.phone}
                      {addr.isDefault && <Tag color="purple" style={{ marginLeft: 8, fontSize: 11 }}>Mặc định</Tag>}
                    </div>
                    <div style={{ color: '#636E72', fontSize: '0.88rem', marginTop: 2 }}>{addr.fullAddress}</div>
                  </div>
                </Radio>
              ))}
            </Radio.Group>
          )}
        </div>

        {/* SẢN PHẨM */}
        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>Sản phẩm</h3>
          {cart?.items?.map(item => (
            <div key={item.id} style={{ display: 'flex', gap: 12, alignItems: 'center', padding: '8px 0', borderBottom: '1px solid #f0f0f0' }}>
              <img src={getImageUrl(item.imageUrl) || 'https://via.placeholder.com/60'} alt="" style={{ width: 60, height: 60, borderRadius: 8, objectFit: 'cover' }} />
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 500 }}>{item.productName}</div>
                <div style={{ color: '#636E72', fontSize: '0.8rem' }}>{formatSize(item.size)} / {item.color} × {item.quantity}</div>
              </div>
              <div style={{ fontWeight: 600 }}>{formatVND(item.totalPrice)}</div>
            </div>
          ))}
        </div>

        {/* PHƯƠNG THỨC THANH TOÁN */}
        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>Phương thức thanh toán</h3>
          <Radio.Group value={paymentMethod} onChange={e => setPaymentMethod(e.target.value)}>
            <Radio.Button value="COD" style={{ borderRadius: 8, marginRight: 8 }}>Khi nhận hàng</Radio.Button>
            <Radio.Button value="BANK_TRANSFER" style={{ borderRadius: 8, marginRight: 8 }}>Chuyển khoản</Radio.Button>
            <Radio.Button 
              value="BALANCE" 
              style={{ borderRadius: 8 }} 
              disabled={!user?.balance || user.balance < total}
            >
              Số dư ({formatVND(user?.balance || 0)})
            </Radio.Button>
          </Radio.Group>
          {paymentMethod === 'BALANCE' && user?.balance < total && (
             <div style={{ marginTop: 8, color: '#e74c3c', fontSize: '0.85rem' }}>
               Số dư không đủ. Vui lòng chọn phương thức khác.
             </div>
          )}
        </div>

        {/* GHI CHÚ */}
        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>Ghi chú</h3>
          <Input.TextArea rows={3} placeholder="Ghi chú cho đơn hàng (không bắt buộc)"
            value={note} onChange={e => setNote(e.target.value)} />
        </div>

        {/* MÃ KHUYẾN MÃI */}
        <div style={{ background: 'white', borderRadius: 12, padding: 24, marginBottom: 16, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <h3 style={{ marginBottom: 12 }}>Mã khuyến mãi</h3>
          <Space.Compact style={{ width: '100%' }}>
            <Input
              placeholder="Nhập mã khuyến mãi..."
              value={promoCode}
              onChange={e => { setPromoCode(e.target.value); setPromoResult(null); setDiscountAmount(0); }}
              onPressEnter={handleValidatePromo}
              style={{ textTransform: 'uppercase' }}
            />
            <Button type="primary" loading={promoLoading} onClick={handleValidatePromo}>
              Áp dụng
            </Button>
          </Space.Compact>
          {promoResult?.valid && (
            <div style={{ marginTop: 8, color: '#00B894', fontSize: '0.85rem' }}>
              ✓ {promoResult.name} — Giảm {formatVND(promoResult.discountAmount)}
            </div>
          )}
        </div>

        {/* TỔNG TIỀN */}
        <div style={{ background: 'white', borderRadius: 12, padding: 24, boxShadow: '0 2px 8px rgba(0,0,0,0.06)' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
            <span>Tạm tính</span><span>{formatVND(cart?.totalAmount)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
            <span>Phí vận chuyển {shippingFee === 0 && <span style={{fontSize: '0.8rem', color: '#636E72'}}>(Đơn {'>='} 500k)</span>}</span>
            <span>{shippingFee === 0 ? <span style={{ color: '#00B894', fontWeight: 600 }}>Miễn phí</span> : formatVND(shippingFee)}</span>
          </div>
          {discount > 0 && (
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
              <span>Giảm giá</span>
              <span style={{ color: '#e17055', fontWeight: 600 }}>-{formatVND(discount)}</span>
            </div>
          )}
          <Divider style={{ margin: '12px 0' }} />
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span style={{ fontSize: '1.1rem', fontWeight: 600 }}>Tổng thanh toán</span>
            <span style={{ fontSize: '1.5rem', fontWeight: 700, color: '#000000' }}>{formatVND(total)}</span>
          </div>
          <Button type="primary" size="large" block loading={placing} onClick={handlePlaceOrder}
            disabled={!selectedAddressId}
            style={{
              marginTop: 20, height: 50, borderRadius: 12, fontWeight: 600, fontSize: '1rem',
              background: selectedAddressId ? 'linear-gradient(135deg, #000000, #4c4546)' : undefined,
              border: 'none'
            }}>
            {selectedAddressId ? 'Đặt hàng' : 'Vui lòng chọn địa chỉ để tiếp tục'}
          </Button>
        </div>
      </div>

      {/* MODAL THÊM ĐỊA CHỈ */}
      <Modal
        title="Thêm địa chỉ giao hàng"
        open={addModal}
        onCancel={() => {
          setAddModal(false);
          form.resetFields();
          setWards([]);
          setSelectedProvCode(null);
          setSelectedNames({ province: '', ward: '' });
        }}
        onOk={() => form.submit()}
        okText="Lưu địa chỉ"
        cancelText="Hủy"
        confirmLoading={addingAddr}
        width={520}
        afterOpenChange={open => { if (open) loadProvinces(); }}
      >
        <Form form={form} layout="vertical" onFinish={handleAddAddress} style={{ marginTop: 16 }}>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <Form.Item name="receiverName" label="Tên người nhận" rules={[{ required: true, message: 'Bắt buộc' }]}>
              <Input placeholder="Nguyễn Văn A" />
            </Form.Item>
            <Form.Item name="phone" label="Số điện thoại" rules={[{ required: true, message: 'Bắt buộc' }]}>
              <Input placeholder="0912345678" />
            </Form.Item>
          </div>
          <Form.Item name="province" label="Tỉnh / Thành phố" rules={[{ required: true, message: 'Bắt buộc' }]}>
            <Select
              showSearch
              placeholder="Chọn tỉnh thành..."
              options={provinces}
              filterOption={(input, opt) => opt.label.toLowerCase().includes(input.toLowerCase())}
              onChange={handleProvinceChange}
              loading={provinces.length === 0}
              notFoundContent="Đang tải..."
            />
          </Form.Item>
          <Form.Item name="ward" label="Phường / Xã" rules={[{ required: true, message: 'Bắt buộc' }]}>
            <Select
              showSearch
              placeholder={selectedProvCode ? 'Chọn phường / xã...' : 'Chọn tỉnh thành trước'}
              options={wards}
              filterOption={(input, opt) => opt.label.toLowerCase().includes(input.toLowerCase())}
              onChange={handleWardChange}
              loading={loadingWards}
              disabled={!selectedProvCode}
              notFoundContent={loadingWards ? 'Đang tải...' : 'Không có dữ liệu'}
            />
          </Form.Item>
          <Form.Item name="streetAddress" label="Địa chỉ cụ thể" rules={[{ required: true, message: 'Bắt buộc' }]}>
            <Input placeholder="Số nhà, tên đường..." />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
