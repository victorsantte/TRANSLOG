# syntax=docker/dockerfile:1

# ---- Build ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src ./src
RUN ./mvnw -B -DskipTests package

# ---- Runtime ----
FROM eclipse-temurin:25-jre AS runtime
WORKDIR /app

RUN groupadd --system translog \
    && useradd --system --gid translog --home /app translog \
    && mkdir -p /app/storage \
    && chown -R translog:translog /app

COPY --from=build --chown=translog:translog /app/target/translog-backend-0.0.1-SNAPSHOT.jar app.jar

USER translog
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -jar app.jar --server.port=${PORT:-8080}"]
