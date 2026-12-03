# syntax=docker/dockerfile:1
# -----------------------------------------------------------------------------
# Imagem da API de Planos — build multiestágio (Fase 2)
#   Estágio 1 (build):   Maven + JDK 21 compila e empacota o JAR
#   Estágio 2 (runtime): somente JRE 21 + JAR, usuário sem privilégios
# Uso local:  docker build --build-arg APP_VERSION=local -t devops-planos-api:local .
# -----------------------------------------------------------------------------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
# 1) Copia só o pom.xml e baixa dependências: esta camada fica em cache enquanto
#    o pom não muda, acelerando os próximos builds.
COPY pom.xml ./
RUN mvn --batch-mode --quiet dependency:go-offline
# 2) Copia o código e empacota. Os testes já rodaram no job de CI (mvn verify);
#    por isso são pulados aqui, evitando rodar duas vezes no mesmo pipeline.
COPY src ./src
RUN mvn --batch-mode --quiet package -DskipTests

FROM eclipse-temurin:21-jre
ARG APP_VERSION=dev
LABEL org.opencontainers.image.title="devops-planos-api" \
      org.opencontainers.image.description="API de Planos de Internet - DevOps na Pratica (PUCRS)" \
      org.opencontainers.image.source="https://github.com/nevezz19/DevOps_fase1" \
      org.opencontainers.image.version="${APP_VERSION}"
# APP_VERSION aparece em /info e /metrics → rastreabilidade de qual commit está no ar.
# MaxRAMPercentage faz a JVM respeitar o limite de memória do container.
ENV APP_VERSION=${APP_VERSION} \
    APP_ENV=local \
    PORT=8080 \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
WORKDIR /app
COPY --from=build --chown=10001:10001 /app/target/devops-planos-api-*.jar /app/app.jar
USER 10001:10001
EXPOSE 8080
# Healthcheck sem instalar curl/wget (menos pacotes = menor superfície de ataque):
# usa o /dev/tcp do bash para chamar GET /health e procurar "UP" na resposta.
HEALTHCHECK --interval=10s --timeout=3s --start-period=15s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/${PORT:-8080} && printf 'GET /health HTTP/1.1\\r\\nHost: localhost\\r\\nConnection: close\\r\\n\\r\\n' >&3 && grep -q UP <&3"]
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
