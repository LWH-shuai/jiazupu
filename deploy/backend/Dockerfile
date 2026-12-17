# 后端运行镜像：本地/CI 已用 mvn package 打好 jar 放入本目录
# 构建：docker build -t family-backend .
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Shanghai
# 容器内存上限的 75% 作为堆上限，避免 4 核小机 OOM
COPY family-heritage-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
