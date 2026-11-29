# syntax=docker/dockerfile:1
# ---------- Etapa 1: compilar con Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Primero solo el pom: la capa de dependencias se reutiliza si no cambia
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Las pruebas ya corren en CI (mvn verify); aquí solo se empaqueta
RUN mvn -B -q -DskipTests package \
 && cp target/bibliotech-backend-*.jar /app/app.jar

# ---------- Etapa 2: imagen de ejecución mínima ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
# Usuario sin privilegios
RUN addgroup -S bibliotech && adduser -S -G bibliotech -H -s /sbin/nologin bibliotech
COPY --from=build --chown=bibliotech:bibliotech /app/app.jar app.jar
USER bibliotech

ENV SPRING_PROFILES_ACTIVE=prod \
    PORT=8080 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT}/actuator/health" | grep -q UP || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
