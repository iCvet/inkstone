# syntax=docker/dockerfile:1
# Nginx 镜像：站点配置 + 前端三端静态包（architecture.md 6.1 / 7.2，T-003）。
# 构建上下文为仓库根目录，只放入 deploy/nginx/ 与三端构建产物（见同目录 Dockerfile.dockerignore）：
#   cd frontend; npm run build      # 输出 apps/buyer/dist（/）、apps/merchant/dist（/merchant/）、apps/ops/dist（/ops/）
FROM nginx:1.28.3-alpine

ARG INKSTONE_VERSION=0.1.0-SNAPSHOT
LABEL org.opencontainers.image.title="inkstone-nginx" \
      org.opencontainers.image.version="${INKSTONE_VERSION}" \
      org.opencontainers.image.description="砚台文化电商平台 Nginx（三端静态资源 + /api/v1/ 反向代理）"

# 去掉镜像自带的默认站点，换成本项目配置
RUN rm -f /etc/nginx/conf.d/default.conf \
    && mkdir -p /srv/www /srv/downloads /data/files

COPY deploy/nginx/nginx.conf /etc/nginx/nginx.conf
COPY deploy/nginx/conf.d/ /etc/nginx/conf.d/
COPY deploy/nginx/snippets/ /etc/nginx/snippets/
COPY frontend/apps/buyer/dist/ /srv/www/buyer/
COPY frontend/apps/merchant/dist/ /srv/www/merchant/
COPY frontend/apps/ops/dist/ /srv/www/ops/

# 构建时校验配置语法（proxy_pass 使用变量 + Docker 内置 DNS，不要求构建时能解析 app）
RUN nginx -t

HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
