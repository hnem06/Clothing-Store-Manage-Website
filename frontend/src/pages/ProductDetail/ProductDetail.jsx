import { useState, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Row, Col, Button, Tag, Rate, InputNumber, Spin, message, Breadcrumb, Divider, Modal } from 'antd';
import { ShoppingCartOutlined, HeartOutlined, HeartFilled, CheckOutlined, ColumnHeightOutlined } from '@ant-design/icons';
import { getProductBySlug } from '../../api/productApi';
import { addToCart } from '../../api/cartApi';
import { getProductReviews, createReview, canReview as canReviewApi } from '../../api/reviewApi';
import { addToWishlist, removeFromWishlist, getMyWishlist } from '../../api/wishlistApi';
import { formatVND, formatSize, getImageUrl } from '../../utils/helpers';
import { useAuth } from '../../context/AuthContext';
import { useCart } from '../../context/CartContext';

export default function ProductDetail() {
  const { slug } = useParams();
  const { user } = useAuth();
  const { refreshCart } = useCart();
  const navigate = useNavigate();
  const [product, setProduct] = useState(null);
  const [loading, setLoading] = useState(true);
  const [selectedColor, setSelectedColor] = useState(null);
  const [selectedSize, setSelectedSize] = useState(null);
  const [quantity, setQuantity] = useState(1);
  const [mainImage, setMainImage] = useState(0);
  const [adding, setAdding] = useState(false);
  const [sizeChartOpen, setSizeChartOpen] = useState(false);
  const [reviews, setReviews] = useState([]);
  const [reviewLoading, setReviewLoading] = useState(false);
  const [reviewPage, setReviewPage] = useState(0);
  const [reviewTotal, setReviewTotal] = useState(0);
  const [reviewRating, setReviewRating] = useState(5);
  const [reviewComment, setReviewComment] = useState('');
  const [submittingReview, setSubmittingReview] = useState(false);
  const [isWishlisted, setIsWishlisted] = useState(false);
  const [wishlistLoading, setWishlistLoading] = useState(false);
  const [canReviewProduct, setCanReviewProduct] = useState(false);
  const [descExpanded, setDescExpanded] = useState(false);
  const [descOverflow, setDescOverflow] = useState(false);
  const descRef = useRef(null);

  useEffect(() => {
    setLoading(true);
    getProductBySlug(slug).then(r => {
      const p = r.data.data;
      setProduct(p);
      if (p.variants?.length > 0) {
        setSelectedColor(p.variants[0].color);
        setSelectedSize(p.variants[0].size);
        // Chuyển tới ảnh đại diện của màu đầu tiên
        if (p.variants[0].imageIndex != null) {
          setMainImage(p.variants[0].imageIndex);
        }
      }
    }).finally(() => setLoading(false));
  }, [slug]);

  useEffect(() => {
    if (descRef.current) {
      setDescOverflow(descRef.current.scrollHeight > 320);
    }
  }, [product?.description]);

  const fetchReviews = () => {
    if (!product?.id) return;
    setReviewLoading(true);
    getProductReviews(product.id, reviewPage, 5)
      .then(r => {
        const data = r.data.data;
        setReviews(data.content || []);
        setReviewTotal(data.totalElements || 0);
      })
      .catch(() => { })
      .finally(() => setReviewLoading(false));
  };

  useEffect(() => { fetchReviews(); }, [product?.id, reviewPage]);

  useEffect(() => {
    if (!user || !product?.id) return;
    getMyWishlist()
      .then(r => {
        const list = r.data.data || [];
        setIsWishlisted(list.some(i => i.productId === product.id));
      })
      .catch(() => { });
    canReviewApi(product.id)
      .then(r => setCanReviewProduct(r.data.data === true))
      .catch(() => setCanReviewProduct(false));
  }, [user, product?.id]);

  const handleToggleWishlist = async () => {
    if (!user) { navigate('/login'); return; }
    setWishlistLoading(true);
    try {
      if (isWishlisted) {
        await removeFromWishlist(product.id);
        message.success('Đã xóa khỏi yêu thích');
        setIsWishlisted(false);
      } else {
        await addToWishlist(product.id);
        message.success('Đã thêm vào yêu thích');
        setIsWishlisted(true);
      }
    } catch (e) {
      message.error(e.response?.data?.message || 'Lỗi');
    } finally {
      setWishlistLoading(false);
    }
  };

  const handleSubmitReview = async () => {
    if (!user) { navigate('/login'); return; }
    if (!reviewComment.trim()) { message.warning('Vui lòng nhập nội dung đánh giá'); return; }
    setSubmittingReview(true);
    try {
      await createReview(product.id, { rating: reviewRating, comment: reviewComment.trim() });
      message.success('Đánh giá đã được gửi, chờ phê duyệt');
      setReviewComment('');
      setReviewRating(5);
      setCanReviewProduct(false);
      fetchReviews();
    } catch (e) {
      message.error(e.response?.data?.message || 'Không thể gửi đánh giá');
    } finally {
      setSubmittingReview(false);
    }
  };

  if (loading) return <div style={{ textAlign: 'center', padding: 100 }}><Spin size="large" /></div>;
  if (!product) return <div style={{ padding: 100, textAlign: 'center' }}>Sản phẩm không tồn tại</div>;

  const colors = [...new Set(product.variants?.map(v => v.color) || [])];
  const sizes = [...new Set(product.variants?.filter(v => v.color === selectedColor).map(v => v.size) || [])];
  const selectedVariant = product.variants?.find(v => v.color === selectedColor && v.size === selectedSize);
  const price = product.salePrice || product.basePrice;
  const finalPrice = selectedVariant ? price + (selectedVariant.priceAdjustment || 0) : price;
  const hasImages = product.images?.length > 0;
  const sizeChartIndex = hasImages ? product.images.length - 1 : null;

  const handleColorSelect = (color) => {
    setSelectedColor(color);
    const variant = product.variants?.find(v => v.color === color);
    if (variant) {
      setSelectedSize(variant.size);
      // Chuyển tới ảnh đại diện của màu
      if (variant.imageIndex != null && variant.imageIndex < product.images?.length) {
        setMainImage(variant.imageIndex);
      }
    }
  };

  const handleAddToCart = async () => {
    if (!user) { navigate('/login'); return; }
    if (!selectedVariant) { message.warning('Vui lòng chọn size và màu'); return; }
    setAdding(true);
    try {
      await addToCart({ variantId: selectedVariant.id, quantity });
      message.success('Đã thêm vào giỏ hàng!');
      refreshCart();
    } catch (e) { message.error(e.response?.data?.message || 'Lỗi'); }
    finally { setAdding(false); }
  };

  return (
    <div className="section">
      <div className="container">
        <Breadcrumb style={{ marginBottom: 24 }} items={[
          { title: <a onClick={() => navigate('/')}>Trang chủ</a> },
          { title: <a onClick={() => navigate('/products')}>Tất cả sản phẩm</a> },
          { title: product.name }
        ]} />

        <Row gutter={[40, 40]}>
          <Col xs={24} md={12}>
            <div style={{ position: 'sticky', top: 88 }}>
              <div style={{ borderRadius: 16, overflow: 'hidden', background: '#f8f8f8', aspectRatio: '3/4', marginBottom: 12 }}>
                <img src={getImageUrl(product.images?.[mainImage]?.imageUrl)} alt={product.name}
                  style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
              </div>
              {product.images?.length > 1 && (
                <div style={{ display: 'flex', gap: 8 }}>
                  {product.images.map((img, i) => (
                    <div key={i} onClick={() => setMainImage(i)}
                      style={{
                        width: 72, height: 72, borderRadius: 8, overflow: 'hidden', cursor: 'pointer',
                        border: mainImage === i ? '3px solid #000000' : '3px solid transparent', transition: 'all 0.2s'
                      }}>
                      <img src={getImageUrl(img.imageUrl)} alt="" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                    </div>
                  ))}
                </div>
              )}
            </div>
          </Col>

          <Col xs={24} md={12}>
            <Tag color="purple" style={{ marginBottom: 8 }}>{product.categoryName}</Tag>
            <h1 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: 12 }}>{product.name}</h1>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 20 }}>
              <Rate disabled defaultValue={product.avgRating || 0} allowHalf style={{ fontSize: 16 }} />
              <span style={{ color: '#636E72' }}>({product.reviewCount || 0} đánh giá)</span>
            </div>

            <div style={{ display: 'flex', alignItems: 'baseline', gap: 12, marginBottom: 12 }}>
              <span style={{ fontSize: '2rem', fontWeight: 700, color: '#000000' }}>{formatVND(finalPrice)}</span>
              {product.salePrice && <span style={{ fontSize: '1.1rem', color: '#b2bec3', textDecoration: 'line-through' }}>{formatVND(product.basePrice)}</span>}
              {product.salePrice && <Tag color="red">-{Math.round((1 - product.salePrice / product.basePrice) * 100)}%</Tag>}
            </div>

            <Button
              icon={isWishlisted ? <HeartFilled style={{ color: '#e17055' }} /> : <HeartOutlined />}
              loading={wishlistLoading}
              onClick={handleToggleWishlist}
              style={{ marginBottom: 16 }}
            >
              {isWishlisted ? 'Đã yêu thích' : 'Thêm vào yêu thích'}
            </Button>

            {selectedVariant?.sku && (
              <div style={{ marginBottom: 24, display: 'flex', alignItems: 'center', gap: 8 }}>
                <span style={{ fontSize: '0.85rem', color: '#888' }}>SKU:</span>
                <span style={{ fontFamily: 'monospace', fontSize: '0.9rem', color: '#2d3436', background: '#f1f2f6', padding: '2px 10px', borderRadius: 6, fontWeight: 600, letterSpacing: '0.5px' }}>{selectedVariant.sku}</span>
              </div>
            )}

            <Divider />

            {/* Color */}
            <div style={{ marginBottom: 20 }}>
              <div style={{ fontWeight: 600, marginBottom: 8 }}>Màu sắc: <span style={{ fontWeight: 400 }}>{selectedColor}</span></div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {colors.map(c => {
                  const variant = product.variants?.find(v => v.color === c);
                  return (
                    <Button key={c} onClick={() => handleColorSelect(c)}
                      type={selectedColor === c ? 'primary' : 'default'}
                      style={{ borderRadius: 8, display: 'flex', alignItems: 'center', gap: 6, height: 38 }}>
                      {variant?.colorCode && <span style={{ width: 16, height: 16, borderRadius: '50%', background: variant.colorCode, border: '1px solid #ddd', display: 'inline-block' }} />}
                      {c}
                    </Button>
                  );
                })}
              </div>
            </div>

            {/* Size */}
            <div style={{ marginBottom: 20 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 8 }}>
                <span style={{ fontWeight: 600 }}>Size:</span>
                {sizeChartIndex != null && product.images.length > 1 && (
                  <Button
                    type="link"
                    size="small"
                    icon={<ColumnHeightOutlined />}
                    onClick={() => setSizeChartOpen(true)}
                    style={{ padding: 0, fontSize: '0.85rem' }}
                  >
                    Tham khảo kích cỡ
                  </Button>
                )}
              </div>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {sizes.map(s => (
                  <Button key={s} onClick={() => setSelectedSize(s)}
                    type={selectedSize === s ? 'primary' : 'default'}
                    style={{ borderRadius: 8, minWidth: 48, height: 40 }}>
                    {formatSize(s)}
                  </Button>
                ))}
              </div>
            </div>

            {/* Stock */}
            {selectedVariant && (
              <div style={{ marginBottom: 20, color: selectedVariant.stockQuantity > 0 ? '#00B894' : '#E17055' }}>
                <CheckOutlined /> {selectedVariant.stockQuantity > 0 ? `Còn ${selectedVariant.stockQuantity} sản phẩm` : 'Hết hàng'}
              </div>
            )}

            {/* Quantity + Add to cart */}
            <div style={{ display: 'flex', gap: 12, alignItems: 'center', marginBottom: 24 }}>
              <InputNumber min={1} max={selectedVariant?.stockQuantity || 99} value={quantity}
                onChange={v => setQuantity(v)} style={{ width: 100 }} size="large" />
              <Button type="primary" size="large" icon={<ShoppingCartOutlined />}
                onClick={handleAddToCart} loading={adding}
                disabled={!selectedVariant || selectedVariant.stockQuantity === 0}
                style={{ flex: 1, height: 50, borderRadius: 12, fontWeight: 600, fontSize: '1rem' }}>
                Thêm vào giỏ hàng
              </Button>
            </div>

            <Divider />

            {/* Description */}
            <div>
              <h3 style={{ marginBottom: 12 }}>Mô tả sản phẩm</h3>
              <div style={{ position: 'relative' }}>
                <div
                  ref={descRef}
                  style={{
                    color: '#636E72', lineHeight: 1.8,
                    maxHeight: descExpanded ? 'none' : 320,
                    overflow: 'hidden',
                    transition: 'max-height 0.35s ease',
                    wordBreak: 'break-word',
                    overflowWrap: 'break-word',
                  }}
                  dangerouslySetInnerHTML={{ __html: product.description || '' }}
                />
                {descOverflow && !descExpanded && (
                  <div style={{
                    position: 'absolute', bottom: 0, left: 0, right: 0, height: 60,
                    background: 'linear-gradient(to bottom, rgba(255,255,255,0), rgba(255,255,255,1))',
                    pointerEvents: 'none',
                  }} />
                )}
              </div>
              {descOverflow && (
                <div
                  onClick={() => setDescExpanded(prev => !prev)}
                  style={{
                    color: '#000000', cursor: 'pointer', fontWeight: 600,
                    marginTop: 8, fontSize: '0.9rem', userSelect: 'none',
                    display: 'inline-flex', alignItems: 'center', gap: 4,
                  }}
                >
                  {descExpanded ? 'Thu gọn' : 'Xem thêm'}
                </div>
              )}
              <div style={{ marginTop: 16, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                {product.brand && <div><strong>Thương hiệu:</strong> {product.brand}</div>}
                {product.material && <div><strong>Chất liệu:</strong> {product.material}</div>}
                {product.gender && <div><strong>Giới tính:</strong> {product.gender === 'NAM' ? 'Nam' : product.gender === 'NU' ? 'Nữ' : 'Unisex'}</div>}
              </div>
            </div>

            <Divider />

            {/* Reviews */}
            <div>
              <h3 style={{ marginBottom: 16 }}>Đánh giá ({reviewTotal})</h3>

              {/* Review Form */}
              {canReviewProduct && (
                <div style={{ background: '#f8f9fa', borderRadius: 12, padding: 16, marginBottom: 20 }}>
                  <div style={{ fontWeight: 600, marginBottom: 8 }}>Viết đánh giá</div>
                  <Rate value={reviewRating} onChange={setReviewRating} style={{ marginBottom: 8, display: 'block' }} />
                  <div style={{ display: 'flex', gap: 8 }}>
                    <input
                      type="text"
                      placeholder="Chia sẻ trải nghiệm của bạn..."
                      value={reviewComment}
                      onChange={e => setReviewComment(e.target.value)}
                      style={{
                        flex: 1, padding: '10px 14px', borderRadius: 8, border: '1px solid #d9d9d9',
                        fontSize: 14, outline: 'none'
                      }}
                      onKeyDown={e => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleSubmitReview(); } }}
                    />
                    <Button type="primary" loading={submittingReview} onClick={handleSubmitReview}>
                      Gửi
                    </Button>
                  </div>
                </div>
              )}

              {/* Review List */}
              {reviewLoading ? (
                <Spin />
              ) : reviews.length === 0 ? (
                <div style={{ color: '#888', textAlign: 'center', padding: 24 }}>Chưa có đánh giá nào</div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
                  {reviews.map(r => (
                    <div key={r.id} style={{ borderBottom: '1px solid #f0f0f0', paddingBottom: 16 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
                        <span style={{ fontWeight: 600 }}>{r.userName || 'Khách hàng'}</span>
                        <Rate disabled defaultValue={r.rating} style={{ fontSize: 12 }} />
                      </div>
                      <div style={{ color: '#636E72', fontSize: '0.9rem' }}>{r.comment}</div>
                    </div>
                  ))}
                  {reviewTotal > 5 && (
                    <div style={{ display: 'flex', justifyContent: 'center', gap: 8 }}>
                      <Button disabled={reviewPage === 0} onClick={() => setReviewPage(p => p - 1)}>Trước</Button>
                      <Button disabled={(reviewPage + 1) * 5 >= reviewTotal} onClick={() => setReviewPage(p => p + 1)}>Sau</Button>
                    </div>
                  )}
                </div>
              )}
            </div>
          </Col>
        </Row>
        {/* Size Chart Modal */}
        <Modal
          title="Bảng tham khảo kích cỡ"
          open={sizeChartOpen}
          onCancel={() => setSizeChartOpen(false)}
          footer={null}
          width={720}
          centered
          styles={{ body: { padding: 0, textAlign: 'center' } }}
        >
          {sizeChartIndex != null && product.images?.[sizeChartIndex] && (
            <img
              src={getImageUrl(product.images[sizeChartIndex].imageUrl)}
              alt="Bảng kích cỡ"
              style={{ width: '100%', borderRadius: 8 }}
            />
          )}
        </Modal>
      </div>
    </div>
  );
}
