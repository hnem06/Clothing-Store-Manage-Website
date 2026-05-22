import { useState, useEffect } from 'react';
import { Table, Tag, Select, Button, message, Modal } from 'antd';
import { getAllOrders, updateOrderStatus } from '../../../api/orderApi';
import { formatVND, getStatusColor, getStatusText, getImageUrl } from '../../../utils/helpers';

const statusFlow = ['PENDING_PAYMENT', 'PENDING', 'CONFIRMED', 'PROCESSING', 'SHIPPING', 'DELIVERED'];

export default function AdminOrders() {
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [filterStatus, setFilterStatus] = useState(undefined);

  const fetchOrders = () => {
    setLoading(true);
    getAllOrders({ page, size: 10, status: filterStatus })
      .then(r => { setOrders(r.data.data.content); setTotal(r.data.data.totalElements); })
      .finally(() => setLoading(false));
  };

  useEffect(() => { fetchOrders(); }, [page, filterStatus]);

  const handleUpdateStatus = (id, status) => {
    Modal.confirm({
      title: `Cập nhật trạng thái → ${getStatusText(status)}?`,
      onOk: async () => {
        try {
          await updateOrderStatus(id, status);
          message.success('Cập nhật thành công');
          fetchOrders();
        } catch (e) { message.error('Lỗi cập nhật'); }
      }
    });
  };

  const columns = [
    { title: 'Mã ĐH', dataIndex: 'orderCode', render: v => <span style={{ fontWeight: 600 }}>{v}</span> },
    { title: 'Khách hàng', key: 'customer', render: (_, r) => <div><div style={{ fontWeight: 500 }}>{r.customerName}</div><div style={{ fontSize: '0.8rem', color: '#636E72' }}>{r.customerEmail}</div></div> },
    { title: 'Tổng tiền', dataIndex: 'totalAmount', render: v => <span style={{ fontWeight: 600, color: '#000000' }}>{formatVND(v)}</span> },
    { title: 'Trạng thái', dataIndex: 'status', render: v => <Tag color={getStatusColor(v)}>{getStatusText(v)}</Tag> },
    {
      title: 'Thanh toán', key: 'payment', render: (_, r) => (
        <span>
          <Tag>{r.payment?.method === 'COD' ? 'COD' : 'CK'}</Tag>
          {r.payment?.status === 'COMPLETED' && <Tag color="green" style={{ fontSize: '0.7rem' }}>Đã TT</Tag>}
          {r.status === 'PENDING_PAYMENT' && <Tag color="orange" style={{ fontSize: '0.7rem' }}>Chờ TT</Tag>}
        </span>
      )
    },
    { title: 'Ngày đặt', dataIndex: 'createdAt', render: v => new Date(v).toLocaleDateString('vi-VN') },
    {
      title: 'Hành động', key: 'actions', render: (_, r) => {
        const currentIdx = statusFlow.indexOf(r.status);
        const nextStatus = currentIdx >= 0 && currentIdx < statusFlow.length - 1 ? statusFlow[currentIdx + 1] : null;
        return nextStatus ? (
          <Button size="small" type="primary" onClick={() => handleUpdateStatus(r.id, nextStatus)}
            style={{ borderRadius: 6 }}>→ {getStatusText(nextStatus)}</Button>
        ) : r.status === 'DELIVERED' ? <Tag color="green">✅ Hoàn thành</Tag> : '-';
      }
    }
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 24 }}>
        <h1 style={{ fontSize: '1.5rem', fontWeight: 700 }}>Quản Lý Đơn Hàng</h1>
        <Select placeholder="Lọc trạng thái" value={filterStatus} onChange={v => { setFilterStatus(v); setPage(0); }}
          allowClear style={{ width: 180 }}
          options={statusFlow.map(s => ({ value: s, label: getStatusText(s) }))} />
      </div>

      <Table columns={columns} dataSource={orders} rowKey="id" loading={loading}
        pagination={{ current: page + 1, total, pageSize: 10, onChange: p => setPage(p - 1) }}
        style={{ background: 'white', borderRadius: 12 }}
        expandable={{
          expandedRowRender: (record) => (
            <div style={{ padding: '8px 0' }}>
              <div style={{ marginBottom: 8 }}><strong>Địa chỉ:</strong> {record.shippingAddress}</div>
              {record.note && <div style={{ marginBottom: 8 }}><strong>Ghi chú:</strong> {record.note}</div>}
              {record.cancelReason && (
                <div style={{ marginBottom: 8, padding: '6px 12px', background: '#FFF3CD', borderRadius: 6, color: '#856404' }}>
                  <strong>Lý do hủy:</strong> {record.cancelReason}
                </div>
              )}
              <table style={{ width: '100%', fontSize: '0.85rem' }}>
                <thead><tr style={{ borderBottom: '1px solid #f0f0f0' }}>
                  <th style={{ textAlign: 'left', padding: 4, width: 60 }}></th>
                  <th style={{ textAlign: 'left', padding: 4 }}>Sản phẩm</th>
                  <th>Size/Màu</th><th>SL</th><th style={{ textAlign: 'right' }}>Thành tiền</th>
                </tr></thead>
                <tbody>
                  {record.items?.map(item => (
                    <tr key={item.id} style={{ borderBottom: '1px solid #f5f5f5' }}>
                      <td style={{ padding: 4 }}>
                        {item.imageUrl ? (
                          <img src={getImageUrl(item.imageUrl)} alt={item.productName}
                            style={{ width: 48, height: 48, objectFit: 'cover', borderRadius: 8, border: '1px solid #f0f0f0' }} />
                        ) : (
                          <div style={{ width: 48, height: 48, borderRadius: 8, background: '#f5f5f5', display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#ccc', fontSize: 18 }}>📷</div>
                        )}
                      </td>
                      <td style={{ padding: 4 }}>{item.productName}</td>
                      <td style={{ textAlign: 'center' }}>{item.size}/{item.color}</td>
                      <td style={{ textAlign: 'center' }}>{item.quantity}</td>
                      <td style={{ textAlign: 'right' }}>{formatVND(item.totalPrice)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        }}
      />
    </div>
  );
}
