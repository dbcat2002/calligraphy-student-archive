#!/bin/bash
set -e

echo "=== 学员档案系统 - 启动服务 ==="

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
cd "$SCRIPT_DIR"

# 1. 检查 .env
if [ ! -f .env ]; then
  echo "[ERROR] 未找到 .env，请先配置："
  echo "  cp .env.example .env"
  echo "  vim .env"
  exit 1
fi

# 2. 检查构建产物
if [ ! -f backend/build/calligraphy-backend.jar ]; then
  echo "[ERROR] 未找到 backend/build/calligraphy-backend.jar"
  echo "  请先在开发机运行: bash build.sh"
  exit 1
fi

if [ ! -d frontend/build/dist ]; then
  echo "[ERROR] 未找到 frontend/build/dist/"
  echo "  请先在开发机运行: bash build.sh"
  exit 1
fi

# 3. 启动
echo "启动 Docker 容器..."
docker compose --env-file .env up -d --build

echo ""
echo "=== 服务已启动 ==="
echo "访问地址: http://localhost:$(grep APP_PORT .env 2>/dev/null | cut -d= -f2 || echo 80)"
echo ""
echo "常用命令："
echo "  查看日志: docker compose logs -f"
echo "  停止服务: docker compose down"
echo "  重启服务: docker compose restart"
