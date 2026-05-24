# syntax=docker/dockerfile:1.7
# =============================================================
# Stage 1 — Builder（含 JDK17 + Maven + Node20，用于编译后端 jar 与可选的 web）
# =============================================================
FROM eclipse-temurin:17-jdk-jammy AS builder

ARG MAVEN_VERSION=3.9.9
ARG NODE_MAJOR=20

ENV MAVEN_HOME=/opt/maven \
    PATH=/opt/maven/bin:$PATH \
    DEBIAN_FRONTEND=noninteractive

# Maven + Node20 + pnpm（pnpm 用 corepack）
RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends curl ca-certificates gnupg git; \
    # Node 20
    curl -fsSL https://deb.nodesource.com/setup_${NODE_MAJOR}.x | bash -; \
    apt-get install -y --no-install-recommends nodejs; \
    corepack enable; corepack prepare pnpm@latest --activate; \
    # Maven
    curl -fsSL https://dlcdn.apache.org/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz \
      -o /tmp/maven.tgz; \
    mkdir -p /opt/maven; \
    tar -xzf /tmp/maven.tgz -C /opt/maven --strip-components=1; \
    rm /tmp/maven.tgz; \
    apt-get clean; rm -rf /var/lib/apt/lists/*

WORKDIR /workspace

# 1. 先拷依赖描述 + 镜像源 settings，提高缓存命中
COPY server/pom.xml server/pom.xml
COPY .mvn-settings.xml .mvn-settings.xml
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -s .mvn-settings.xml -f server/pom.xml -DskipTests dependency:go-offline || true

# 2. 拷源码并构建 web（如果存在）+ server jar
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    --mount=type=cache,target=/workspace/web/node_modules \
    set -eux; \
    if [ -f web/package.json ]; then \
        cd web; \
        if [ -f pnpm-lock.yaml ]; then pnpm install --frozen-lockfile && pnpm build; \
        elif [ -f package-lock.json ]; then npm ci --no-audit --no-fund && npm run build; \
        else npm install --no-audit --no-fund && npm run build; fi; \
        cd ..; \
        # 把构建产物嵌入后端 static
        rm -rf server/src/main/resources/static; \
        mkdir -p server/src/main/resources/static; \
        cp -r web/dist/* server/src/main/resources/static/; \
    fi; \
    mvn -B -s .mvn-settings.xml -f server/pom.xml -DskipTests clean package; \
    cp server/target/kami-auth-server.jar /workspace/app.jar

# =============================================================
# Stage 2 — Runtime（仅 JRE17，运行 jar）
# =============================================================
FROM eclipse-temurin:17-jre-jammy AS runtime

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0 -Dfile.encoding=UTF-8" \
    SPRING_PROFILES_ACTIVE=prod

RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends tzdata curl ca-certificates fonts-dejavu-core; \
    ln -fs /usr/share/zoneinfo/${TZ} /etc/localtime; \
    echo "${TZ}" > /etc/timezone; \
    apt-get clean; rm -rf /var/lib/apt/lists/*; \
    useradd -r -u 1001 -m -d /home/kami kami

WORKDIR /app
COPY --from=builder --chown=kami:kami /workspace/app.jar /app/app.jar

USER kami
EXPOSE 9527

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -fs http://127.0.0.1:9527/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
