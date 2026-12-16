import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';

/** Bỏ dấu tiếng Việt + chữ thường để so khớp: "Áo Thun" ~ "ao thun". */
export const normalizeText = (s) =>
  (s ?? '').toString().normalize('NFD').replace(/[̀-ͯ]/g, '')
    .replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase().trim();

/** true nếu một trong các trường chứa từ khóa (không phân biệt hoa thường / dấu). */
export const matchesKeyword = (keyword, ...fields) => {
  const k = normalizeText(keyword);
  if (!k) return true;
  return fields.some(f => normalizeText(f).includes(k));
};

/** Giá trị chỉ cập nhật sau khi người dùng ngừng gõ `delay` ms (tránh gọi API mỗi phím). */
export function useDebounce(value, delay = 350) {
  const [v, setV] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setV(value), delay);
    return () => clearTimeout(t);
  }, [value, delay]);
  return v;
}

/**
 * Ô tìm kiếm của trang quản trị, đồng bộ với tham số ?q= trên URL:
 * - mở trang từ ô "Tìm nhanh" (…/admin/orders?q=DH2026…) là có ngay kết quả;
 * - F5 / gửi link cho đồng nghiệp vẫn giữ nguyên bộ lọc.
 */
export function useAdminSearch(delay = 350) {
  const [params, setParams] = useSearchParams();
  const urlQ = params.get('q') || '';
  const [text, setText] = useState(urlQ);
  const keyword = useDebounce(text.trim(), delay);

  // Từ khóa (đã debounce) → URL
  useEffect(() => {
    if (keyword === urlQ) return;
    const next = new URLSearchParams(params);
    if (keyword) next.set('q', keyword); else next.delete('q');
    setParams(next, { replace: true });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [keyword]);

  // URL đổi từ bên ngoài (ô Tìm nhanh trên header) → ô nhập
  useEffect(() => {
    if (urlQ !== keyword) setText(urlQ);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [urlQ]);

  return { text, setText, keyword };
}
