package com.cuahang.quanao.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Tạo slug (đường dẫn thân thiện) từ tên tiếng Việt: bỏ dấu, đổi đ → d,
 * mọi ký tự khác chữ/số thành dấu gạch. Ví dụ: "Áo polo basic đen" → "ao-polo-basic-den".
 */
public final class SlugUtil {

    private SlugUtil() {}

    public static String toSlug(String text, String fallback) {
        if (text == null) return fallback;
        String s = text.trim().replace('đ', 'd').replace('Đ', 'D');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        s = s.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
        return s.isEmpty() ? fallback : s;
    }
}
