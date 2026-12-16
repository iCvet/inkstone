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

# 非 root 运行；构建时（root）清掉基础镜像自带的 /tmp 内容（如 root 属主的 hsperfdata_root），使启动时 inkstone 用户的 rm 不报错；
# /data/files 为 files 卷挂载点（公开 public/、私有 private/，ADR-011），/app/logs 为日志卷挂载点
RUN addgroup -S -g 10001 inkstone \
    && adduser -S -D -H -u 10001 -G inkstone -s /sbin/nologin inkstone \
    && mkdir -p /app/logs /app/config /data/files/public /data/files/private \
    && chown -R inkstone:inkstone /app /data/files \
    && rm -rf /tmp/* /tmp/.[!.]* \
    && chmod 1777 /tmp

WORKDIR /app
COPY --chown=inkstone:inkstone backend/target/inkstone.jar /app/inkstone.jar

USER inkstone

# 全栈 Asia/Shanghai（NFR-018，CR-T-001 第 4 条：容器内固定 JVM 默认时区）；堆上限 768MB（容器上限 1.5GB，余量留给堆外：图片解码缓冲、元空间、线程栈，architecture.md 7.2 / 13.22）
ENV TZ=Asia/Shanghai \
    INKSTONE_LOG_DIR=/app/logs \
    JAVA_OPTS="-Xms256m -Xmx768m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError -Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8"

EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=120s --retries=6 \
    CMD wget -q -O - http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

# 启动前清空容器内 /tmp（上传 / 缩略图的临时文件在异常退出后可能残留；/tmp 不是卷，architecture.md 7.5）；exec 让 java 成为 PID 1 并直接收到停止信号
ENTRYPOINT ["sh", "-c", "rm -rf /tmp/*; exec java $JAVA_OPTS -jar /app/inkstone.jar"]
