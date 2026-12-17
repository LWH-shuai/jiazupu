# Jenkins CI 服务器镜像：只装 rsync（几秒完成）
# docker 命令和 compose 插件都不装，运行时直接挂载宿主机的
FROM jenkins/jenkins:lts

USER root
# 换用腾讯云内网 Debian 源，只装 rsync + curl
RUN sed -i 's@deb.debian.org@mirrors.tencentyun.com@g' /etc/apt/sources.list.d/debian.sources \
    && apt-get update \
    && apt-get install -y --no-install-recommends rsync curl \
    && rm -rf /var/lib/apt/lists/*

# 保持 root 运行：省去 docker.sock 用户组映射问题（单机自用足够安全）
USER root
