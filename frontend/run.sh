#!/bin/bash
# ============================================
#  Frontend - React + Vite
# ============================================

echo "=========================================="
echo "  Khởi động Frontend React + Vite..."
echo "=========================================="

# Chuyển đến thư mục frontend
cd "$(dirname "$0")" || exit 1

# Kiểm tra Node.js
if ! command -v node &> /dev/null; then
    echo "❌ Lỗi: Chưa cài đặt Node.js. Vui lòng cài Node.js 18+."
    exit 1
fi

echo "✅ Node.js: $(node -v)"
echo "✅ npm: $(npm -v)"

# Cài đặt thư viện nếu chưa có
if [ ! -d "node_modules" ]; then
    echo "📦 Đang cài đặt thư viện..."
    npm install
else
    echo "📦 Thư viện đã được cài đặt."
fi

# Chạy Vite dev server
echo "🚀 Đang khởi động Vite dev server..."
npm run dev
