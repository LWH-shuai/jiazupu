# 前端镜像（多阶段构建：容器内自动 npm build，不再需要本地打包 dist）
# 由 docker-compose.yml 自动构建，无需手动执行

# ---- 阶段一：Node 构建 ----
FROM node:20-alpine AS build
WORKDIR /src
# 先复制依赖清单安装依赖：源码没改时走 Docker 缓存
COPY package*.json ./
RUN npm config set registry https://registry.npmmirror.com && (npm ci || npm install)
COPY . .
RUN npm run build

# ---- 阶段二：Nginx 运行 ----
FROM nginx:1.27-alpine
ENV TZ=Asia/Shanghai
COPY --from=build /src/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
