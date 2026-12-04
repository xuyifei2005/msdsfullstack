# MSDS 后端生产运行时镜像（轻量版，直接使用已构建的 ruoyi-admin.jar）
FROM eclipse-temurin:17-jre

WORKDIR /app

# 安装健康检查与中文字体支持所需的最小依赖
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
    curl \
    fontconfig \
    fonts-wqy-microhei \
    && rm -rf /var/lib/apt/lists/*

# 非 root 用户运行
RUN groupadd -r msds && useradd -r -g msds msds

COPY app.jar app.jar

RUN mkdir -p /app/logs /app/uploadPath && chown -R msds:msds /app

USER msds

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=300s --retries=3 \
    CMD curl -f http://127.0.0.1:8080/ || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar --spring.profiles.active=prod"]
