# 前端 - 面试辅助助手

Vue 3 + Vite 前端项目。

## 本地开发

```bash
npm install
npm run dev
```

前端运行在 `http://localhost:3000`，API 自动代理到 `http://localhost:8080`。

## Docker 构建

```bash
# 构建镜像
docker build -t ai-frontend .

# 运行容器
docker run -p 3000:80 ai-frontend
```

## 访问地址

| 环境 | 地址 |
|------|------|
| 前端页面 | http://localhost:3000 |
| API 代理 | 自动转发到后端 8080 |