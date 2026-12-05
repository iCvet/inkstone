# syntax=docker/dockerfile:1
# 后端应用镜像（architecture.md 7.2 / 7.3，T-003）。
# 构建上下文为仓库根目录，只放入已在本机构建好的 backend/target/inkstone.jar（见同目录 Dockerfile.dockerignore）：
#   cd backend; .\mvnw.cmd -DskipTests package
# 然后由 deploy/docker-compose.yml 构建（docker compose ... up -d --build）。不在镜像内联网下载 Maven 与依赖。
FROM eclipse-temurin:21.0.13.1_2-jre-alpine

ARG INKSTONE_VERSION=0.1.0-SNAPSHOT
LABEL org.opencontainers.image.title="inkstone-app" \
      org.opencontainers.image.version="${INKSTONE_VERSION}" \
      org.opencontainers.image.description="砚台文化电商平台后端（Spring Boot）"

# 非 root 运行；/data/files 为 files 卷挂载点（公开 public/、私有 private/，ADR-011），/app/logs 为日志卷挂载点
RUN addgroup -S -g 10001 inkstone \
    && adduser -S -D -H -u 10001 -G inkstone -s /sbin/nologin inkstone \
    && mkdir -p /app/logs /app/config /data/files/public /data/files/private \
    && chown -R inkstone:inkstone /app /data/files

WORKDIR /app
COPY --chown=inkstone:inkstone backend/target/inkstone.jar /app/inkstone.jar

USER inkstone

# 全栈 Asia/Shanghai（NFR-018，CR-T-001 第 4 条：容器内固定 JVM 默认时区）；堆上限 1GB（容器上限 1.5GB，7.2）
ENV TZ=Asia/Shanghai \
    INKSTONE_LOG_DIR=/app/logs \
    JAVA_OPTS="-Xms256m -Xmx1g -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError -Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8"

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=120s --retries=6 \
    CMD wget -q -O - http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/inkstone.jar"]
