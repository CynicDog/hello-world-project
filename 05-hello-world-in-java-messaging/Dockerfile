# syntax=docker/dockerfile:1
# One Dockerfile builds either application:
#   docker build --build-arg MODULE=producer -t hello-producer .
#   docker build --build-arg MODULE=consumer -t hello-consumer .

# ---- Stage 1: build the chosen module's jar ----
FROM eclipse-temurin:21-jdk AS build
ARG MODULE
WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
# The subprojects are configured from the root build file, so empty directories are
# enough for Gradle to resolve (and cache) the dependencies before any source is copied.
RUN mkdir -p producer consumer && ./gradlew :producer:dependencies --no-daemon -q || true

COPY producer ./producer
COPY consumer ./consumer
RUN ./gradlew :${MODULE}:bootJar --no-daemon -q

# ---- Stage 2: a JRE, a non-root user, one jar ----
FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app

RUN useradd --system --uid 1001 app
USER app

COPY --from=build /workspace/${MODULE}/build/libs/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
