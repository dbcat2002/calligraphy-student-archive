#!/bin/bash
set -e

echo "=== 学员档案系统 - 本地构建 ==="

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
PROJECT_DIR=$(cd "$SCRIPT_DIR/.." && pwd)

# 1. 构建后端 JAR
echo ""
echo "[1/2] 构建后端 JAR..."
cd "$PROJECT_DIR/calligraphy-backend"
if [ -f mvnw ]; then
  ./mvnw package -DskipTests -B
else
  mvn package -DskipTests -B
fi

JAR_FILE=$(ls target/calligraphy-backend-*.jar | head -1)
if [ -z "$JAR_FILE" ]; then
  echo "[ERROR] 未找到 JAR 文件"
  exit 1
fi
cp "$JAR_FILE" "$SCRIPT_DIR/backend/build/calligraphy-backend.jar"
echo "  -> $(basename $JAR_FILE) -> deploy/backend/build/calligraphy-backend.jar"

# 2. 构建前端 dist
echo ""
echo "[2/2] 构建前端 dist..."
cd "$PROJECT_DIR/calligraphy-frontend"
if [ -f pnpm-lock.yaml ]; then
  pnpm install --frozen-lockfile
  pnpm build
elif [ -f yarn.lock ]; then
  yarn install --frozen-lockfile
  yarn build
else
  npm install --prefer-offline
  npm run build
fi

rm -rf "$SCRIPT_DIR/frontend/build/dist"
cp -r dist "$SCRIPT_DIR/frontend/build/dist"
echo "  -> dist/ -> deploy/frontend/build/dist/"

echo ""
echo "=== 构建完成 ==="
echo "上传 deploy/ 目录到服务器后，运行: bash start.sh"
