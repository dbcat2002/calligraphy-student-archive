#!/bin/bash
set -e

echo "=== 学员档案系统 部署脚本 ==="
echo ""
echo "方式一：Docker 全容器部署（推荐）"
echo "  cd deploy && bash build.sh   # 本地构建"
echo "  上传 deploy/ 到服务器"
echo "  cd deploy && bash start.sh   # 服务器启动"
echo ""
echo "方式二：宝塔面板部署"
echo "  1. 后端: java -jar calligraphy-backend.jar --spring.profiles.active=prod"
echo "  2. 前端: 将 dist/ 放入网站根目录"
echo "  3. Nginx: 参考 deploy/nginx/default.conf"
echo ""
echo "详细步骤请查看 deploy/ 目录"
