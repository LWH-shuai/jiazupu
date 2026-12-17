# 前端运行镜像：本地已用 npm run build 打好 dist 放入本目录
# 构建：docker build -t family-frontend .
FROM nginx:1.27-alpine
ENV TZ=Asia/Shanghai
COPY dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
