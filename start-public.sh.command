#!/bin/bash
# ============================================================
#  Start Public Server via Ngrok (1 tunnel duy nhất)
# Tự động: Kill cũ → Build Frontend → Start Backend → Ngrok
# Double-click file .command này để chạy
# ============================================================

set -e

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
BOLD='\033[1m'
NC='\033[0m'

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
FRONTEND_DIR="$PROJECT_DIR/frontend"
BACKEND_DIR="$PROJECT_DIR/backend"
FRONTEND_DIST="$FRONTEND_DIR/dist"
BACKEND_LOG="$BACKEND_DIR/target/start-public-backend.log"

BACKEND_PORT=8088
BACKEND_PID=""
NGROK_PID=""

# ---- Cleanup on exit ----
cleanup() {
    echo ""
    echo -e "${YELLOW}🛑 Đang dừng tất cả services...${NC}"
    
    # Kill ngrok
    pkill -f "ngrok http" 2>/dev/null || true
    
    # Kill backend nếu script tự start
    if [ -n "$BACKEND_PID" ]; then
        kill $BACKEND_PID 2>/dev/null || true
        # Cũng kill Java process con
        pkill -P $BACKEND_PID 2>/dev/null || true
    fi
    
    echo -e "${GREEN}✅ Đã dừng tất cả. Bye!${NC}"
    exit 0
}

trap cleanup EXIT INT TERM

echo ""
echo -e "${BOLD}${CYAN}╔══════════════════════════════════════════════════╗${NC}"
echo -e "${BOLD}${CYAN}║   🚀  CLOTHING STORE — PUBLIC SERVER LAUNCHER   ║${NC}"
echo -e "${BOLD}${CYAN}╚══════════════════════════════════════════════════╝${NC}"
echo ""

# ---- Check ngrok ----
if ! command -v ngrok &>/dev/null; then
    echo -e "${RED}❌ Ngrok chưa được cài! → brew install ngrok${NC}"
    exit 1
fi

# ---- Tìm Node.js (npx) ----
# Bấm đúp file .command thì Terminal có thể chưa có Node trong PATH
# (cài qua nvm nhưng phiên bản mặc định của nvm chưa cài) → tự tìm bản Node đã cài.
if ! command -v npx &>/dev/null; then
    for NODE_BIN in "$HOME"/.nvm/versions/node/*/bin /opt/homebrew/bin /usr/local/bin; do
        if [ -x "$NODE_BIN/npx" ]; then
            export PATH="$NODE_BIN:$PATH"
            break
        fi
    done
fi
if ! command -v npx &>/dev/null; then
    echo -e "${RED}❌ Không tìm thấy Node.js (npx)! → cài Node 22 trở lên, vd: nvm install 22${NC}"
    exit 1
fi
echo -e "${GREEN}✅ Node $(node -v)${NC}"

# ============================================================
# STEP 0: Kill tất cả services cũ
# ============================================================
echo -e "${CYAN}🔄 STEP 0: Dọn dẹp services cũ...${NC}"
pkill -f ngrok 2>/dev/null || true
lsof -ti :$BACKEND_PORT | xargs kill -9 2>/dev/null || true
sleep 2
if lsof -ti :$BACKEND_PORT >/dev/null 2>&1; then
    echo -e "${RED}   ❌ Cổng $BACKEND_PORT vẫn bị chương trình khác chiếm. Đóng cửa sổ đang chạy backend (vd. backend/run.command) rồi chạy lại.${NC}"
    exit 1
fi
echo -e "${GREEN}   ✅ Đã dọn dẹp xong${NC}"

# ============================================================
# STEP 1: Build Frontend
# ============================================================
echo ""
echo -e "${CYAN}📦 STEP 1: Build Frontend (relative URL cho ngrok)...${NC}"

cd "$FRONTEND_DIR"
npx vite build --mode ngrok
echo -e "${GREEN}   ✅ Frontend build xong → dist/${NC}"

cd "$PROJECT_DIR"

# ============================================================
# STEP 2: Start Backend
# ============================================================
echo ""
echo -e "${CYAN}🖥️  STEP 2: Khởi động Backend + serve frontend...${NC}"

cd "$BACKEND_DIR"
mkdir -p "$(dirname "$BACKEND_LOG")"
APP_FRONTEND_DIR="$FRONTEND_DIST" ./mvnw spring-boot:run \
    -Dspring-boot.run.arguments="--app.frontend.dir=$FRONTEND_DIST" \
    > "$BACKEND_LOG" 2>&1 &
BACKEND_PID=$!
cd "$PROJECT_DIR"

# Chờ chính backend vừa khởi động phục vụ được trang chủ (không nhận nhầm backend khác đang chiếm cổng)
printf "   ⏳ Đang chờ backend"
BACKEND_READY=false
for i in $(seq 1 60); do
    if ! kill -0 $BACKEND_PID 2>/dev/null; then
        echo ""
        echo -e "${RED}   ❌ Backend dừng khi đang khởi động. 15 dòng cuối của $BACKEND_LOG:${NC}"
        tail -n 15 "$BACKEND_LOG"
        exit 1
    fi
    if [ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:$BACKEND_PORT/)" = "200" ]; then
        BACKEND_READY=true
        break
    fi
    printf "."
    sleep 2
done
echo ""

if [ "$BACKEND_READY" = false ]; then
    echo -e "${RED}   ❌ Backend không phục vụ được trang chủ sau 120s. Xem $BACKEND_LOG${NC}"
    exit 1
fi
echo -e "${GREEN}   ✅ Backend đang chạy trên port $BACKEND_PORT (log: $BACKEND_LOG)${NC}"

# ============================================================
# STEP 3: Start Ngrok
# ============================================================
echo ""
echo -e "${CYAN}🌐 STEP 3: Khởi động Ngrok tunnel...${NC}"

ngrok http $BACKEND_PORT > /dev/null 2>&1 &
NGROK_PID=$!

# Lấy public URL
printf "   ⏳ Đang lấy URL"
PUBLIC_URL=""
for i in $(seq 1 15); do
    PUBLIC_URL=$(curl -s http://localhost:4040/api/tunnels 2>/dev/null | \
        python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    for t in data.get('tunnels', []):
        url = t.get('public_url', '')
        if url.startswith('https://'):
            print(url)
            break
except: pass
" 2>/dev/null)
    
    if [ -n "$PUBLIC_URL" ]; then
        break
    fi
    printf "."
    sleep 1
done
echo ""

if [ -z "$PUBLIC_URL" ]; then
    echo -e "${RED}   ❌ Không thể lấy URL ngrok!${NC}"
    exit 1
fi

# ============================================================
# DONE — Hiển thị thông tin
# ============================================================
echo ""
echo -e "${GREEN}╔══════════════════════════════════════════════════════════════╗${NC}"
echo -e "${GREEN}║                                                              ║${NC}"
echo -e "${GREEN}║   ${BOLD}🎉  SERVER PUBLIC ĐÃ SẴN SÀNG!${NC}${GREEN}                            ║${NC}"
echo -e "${GREEN}║                                                              ║${NC}"
echo -e "${GREEN}║   📱 Gửi link này cho bạn bè:                               ║${NC}"
echo -e "${GREEN}║   ${CYAN}${BOLD}${PUBLIC_URL}${NC}${GREEN}${NC}"
echo -e "${GREEN}║                                                              ║${NC}"
echo -e "${GREEN}║   📡 API:     ${CYAN}${PUBLIC_URL}/api${NC}"
echo -e "${GREEN}║   💰 Webhook: ${CYAN}${PUBLIC_URL}/api/webhook/bank${NC}"
echo -e "${GREEN}║                                                              ║${NC}"
echo -e "${GREEN}║   ⚠️  Nhấn Ctrl+C để dừng tất cả                             ║${NC}"
echo -e "${GREEN}║                                                              ║${NC}"
echo -e "${GREEN}╚══════════════════════════════════════════════════════════════╝${NC}"
echo ""
echo -e "${YELLOW}💡 Bạn bè mở link lần đầu → bấm \"Visit Site\" để truy cập${NC}"
echo -e "${YELLOW}📌 Dev local bình thường: cd frontend && npm run dev${NC}"
echo ""

# Giữ script chạy cho đến khi Ctrl+C
wait $NGROK_PID 2>/dev/null
