# 家族传承平台后端镜像（多阶段构建：容器内自动编译，不再需要本地 mvn package）
# 由 docker-compose.yml 自动构建，无需手动执行

# ---- 阶段一：Maven 编译打包 ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# 阿里云 Maven 镜像，加速依赖下载
COPY settings.xml /root/.m2/settings.xml
# 先只复制 pom 下载依赖：源码没改时直接走 Docker 缓存，构建大幅提速
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---- 阶段二：JRE 运行 ----
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Shanghai
# 容器内存上限的 75% 作为堆上限，避免 4 核小机 OOM
COPY --from=build /src/target/family-heritage-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
