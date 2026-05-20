import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Spin } from 'antd';
import { getFeaturedProducts, getProducts } from '../../api/productApi';
import { getCategories } from '../../api/categoryApi';
import { formatVND, getImageUrl } from '../../utils/helpers';

export default function Home() {
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [categoryProducts, setCategoryProducts] = useState({});
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    Promise.all([
      getFeaturedProducts().then(r => setProducts(r.data.data)),
      getCategories().then(r => {
        const cats = r.data.data;
        setCategories(cats);
        return cats;
      })
    ]).then(([, cats]) => {
      const allCats = cats.flatMap(c => c.children?.length > 0 ? c.children : [c]);
      const fetches = allCats.map(cat =>
        getProducts({ categoryId: cat.id, size: 4, sort: 'newest' })
          .then(r => ({ catId: cat.id, products: r.data.data?.content || [] }))
          .catch(() => ({ catId: cat.id, products: [] }))
      );
      return Promise.all(fetches);
    }).then(results => {
      const map = {};
      results.forEach(r => { map[r.catId] = r.products; });
      setCategoryProducts(map);
    }).finally(() => setLoading(false));
  }, []);

  const displayCategories = categories
    .flatMap(c => c.children?.length > 0 ? c.children : [c])
    .filter(c => categoryProducts[c.id]?.length > 0)
    .slice(0, 2);

  const ProductCard = ({ p }) => (
    <article className="card" onClick={() => navigate(`/product/${p.slug}`)}>
      {p.images?.[0] && <img className="card-img" src={getImageUrl(p.images[0].imageUrl)} alt={p.name} />}
      <div className="card-body">
        <h3 className="card-name">{p.name}</h3>
        <p className="card-price">{formatVND(p.salePrice || p.basePrice)}</p>
      </div>
    </article>
  );

  return (
    <div>
      <section className="hero">
        <div className="hero-content">
          <p className="hero-subtitle">Bộ sưu tập mới</p>
          <h1 className="hero-title">Thiết kế tối giản, giữ đúng phong cách dự án Clothing Store</h1>
          <p className="hero-desc">Khám phá bộ sưu tập mới nhất với chất liệu cao cấp, thiết kế hiện đại và giá hợp lý.</p>
          <div className="btn-row">
            <button className="btn btn-primary" onClick={() => navigate('/products')}>Mua ngay</button>
            <button className="btn btn-outline" onClick={() => navigate('/products?sort=newest')}>Xem lookbook</button>
          </div>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <h2 className="section-title">Sản phẩm nổi bật</h2>
          {loading ? (
            <div style={{ textAlign: 'center', padding: '64px 0' }}><Spin size="large" /></div>
          ) : (
            <div className="product-grid">
              {products.slice(0, 4).map(p => <ProductCard key={p.id} p={p} />)}
            </div>
          )}
        </div>
      </section>

      {!loading && displayCategories.map(cat => (
        <section className="section" key={cat.id}>
          <div className="container">
            <h2 className="section-title">{cat.name}</h2>
            <div className="product-grid">
              {(categoryProducts[cat.id] || []).slice(0, 4).map(p => <ProductCard key={p.id} p={p} />)}
            </div>
          </div>
        </section>
      ))}
    </div>
  );
}
