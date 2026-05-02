#!/bin/bash
# ============================================
#  Backend - Spring Boot (Maven Wrapper)
# ============================================

echo "=========================================="
echo "  Khởi động Backend Spring Boot..."
echo "=========================================="

# Chuyển đến thư mục backend
cd "$(dirname "$0")" || exit 1

# Kiểm tra Java
if ! command -v java &> /dev/null; then
    echo "❌ Lỗi: Chưa cài đặt Java. Vui lòng cài JDK 17+."
    exit 1
fi

echo "✅ Java: $(java -version 2>&1 | head -1)"

# Đảm bảo mvnw có quyền thực thi
chmod +x mvnw 2>/dev/null

# Chạy Spring Boot
echo "🚀 Đang khởi động Spring Boot..."
./mvnw spring-boot:run
