#!/bin/bash
# 面试辅助助手 - 一键启动 (Unix/macOS)

set -e

echo "========================================"
echo " 面试辅助助手 - 一键启动"
echo "========================================"
echo ""

# 检查 .env 文件
if [ ! -f ".env" ]; then
    echo "[提示] 未找到 .env 文件，创建模板..."
    echo "AI_API_KEY=your_api_key_here" > .env
    echo "[提示] 请编辑 .env 文件填入 AI_API_KEY"
    echo ""
fi

echo "[1/3] 启动数据库和基础设施..."
docker compose -f ai-assistant/docker-compose.yml up -d mysql mongodb redis
echo "[完成] 数据库已启动"
echo ""

echo "[2/3] 构建并启动后端服务..."
docker compose -f ai-assistant/docker-compose.yml up -d --build ai-server
echo "[完成] 后端服务已启动"
echo ""

echo "[3/3] 构建并启动前端..."
docker compose -f ai-assistant/docker-compose.yml up -d --build ai-frontend
echo "[完成] 前端已启动"
echo ""

echo "========================================"
echo " 所有服务启动完成！"
echo ""
echo " 前端地址: http://localhost:3000"
echo " 后端 API: http://localhost:8080"
echo " Swagger:  http://localhost:8080/swagger-ui.html"
echo ""
echo " 查看日志: docker compose -f ai-assistant/docker-compose.yml logs -f"
echo " 停止服务: docker compose -f ai-assistant/docker-compose.yml down"
echo "========================================"