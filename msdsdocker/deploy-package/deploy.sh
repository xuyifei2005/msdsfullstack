#!/bin/bash
# MSDS 生产环境一键部署脚本
# 服务器: 101.201.253.5
# 部署日期: 2026-12-04
# 使用方法: 在服务器上进入部署目录后执行 bash deploy.sh

set -e

echo "=========================================="
echo "  MSDS 实验室管理系统 - 生产环境部署"
echo "=========================================="
echo ""

DEPLOY_DIR=$(cd "$(dirname "$0")" && pwd)
cd "$DEPLOY_DIR"

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log_info() { echo -e "${GREEN}[INFO]${NC} $1"; }
log_warn() { echo -e "${YELLOW}[WARN]${NC} $1"; }
log_error() { echo -e "${RED}[ERROR]${NC} $1"; }

# 步骤1: 检查 Docker 环境
echo "--- 步骤 1/6: 检查环境 ---"
if ! command -v docker &> /dev/null; then
    log_error "Docker 未安装！"
    exit 1
fi
if ! command -v docker compose &> /dev/null && ! command -v docker-compose &> /dev/null; then
    log_error "Docker Compose 未安装！"
    exit 1
fi
log_info "Docker 环境检查通过"
docker --version

# 步骤2: 加载 Docker 镜像
echo ""
echo "--- 步骤 2/6: 加载 Docker 镜像 ---"
cd images
for image_file in *.tar; do
    if [ -f "$image_file" ]; then
        log_info "加载镜像: $image_file"
        docker load -i "$image_file"
    fi
done
cd ..
log_info "镜像加载完成"

# 步骤3: 检查镜像
echo ""
echo "--- 步骤 3/6: 验证镜像 ---"
docker images | grep -E "msdsnginx|msdsbackend|msdsmysql|msdsredis"
log_info "镜像验证完成"

# 步骤4: 备份旧数据（如果存在）
echo ""
echo "--- 步骤 4/6: 清理旧容器 ---"
docker compose -f docker-compose.prod.yml down 2>/dev/null || true
log_info "旧容器已清理"

# 步骤5: 创建必要目录并设置权限
echo ""
echo "--- 步骤 5/6: 准备目录 ---"
mkdir -p nginx/logs
mkdir -p nginx/html/frontend-dist
chmod -R 755 nginx
log_info "目录准备完成"

# 步骤6: 启动服务
echo ""
echo "--- 步骤 6/6: 启动服务 ---"
docker compose -f docker-compose.prod.yml up -d

echo ""
log_info "等待服务启动..."
sleep 10

# 查看状态
echo ""
echo "=========================================="
echo "  服务状态"
echo "=========================================="
docker compose -f docker-compose.prod.yml ps

echo ""
log_info "部署完成！"
echo ""
echo "访问地址:"
echo "  前端: http://101.201.253.5"
echo "  后端: http://101.201.253.5:18080"
echo ""
echo "常用命令:"
echo "  查看状态: docker compose -f docker-compose.prod.yml ps"
echo "  查看日志: docker compose -f docker-compose.prod.yml logs -f [服务名]"
echo "  停止服务: docker compose -f docker-compose.prod.yml down"
echo "  重启服务: docker compose -f docker-compose.prod.yml restart"
