package com.cuahang.quanao.util;

/** Chuẩn hóa từ khóa tìm kiếm cho các truy vấn LIKE. */
public final class SearchUtil {

    private SearchUtil() {}

    /** "  Áo Polo " → "%áo polo%"; rỗng/null → null (bỏ qua điều kiện tìm kiếm). */
    public static String likePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) return null;
        return "%" + keyword.trim().toLowerCase() + "%";
    }
}
