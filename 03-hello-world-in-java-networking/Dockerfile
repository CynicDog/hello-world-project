# syntax=docker/dockerfile:1
# One Dockerfile for both services. Pick the module at build time:
#   docker build --build-arg MODULE=greeter -t greeter .
#   docker build --build-arg MODULE=hello   -t hello .
ARG MODULE=hello

# ---- Stage 1: build the chosen module's jar ----
FROM eclipse-temurin:21-jdk AS build
ARG MODULE
WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
# Both subprojects are configured from the root build file, so empty directories are enough
# for Gradle to download (and Docker to cache) the dependencies before any source is copied.
RUN mkdir -p greeter hello && ./gradlew :${MODULE}:dependencies --no-daemon -q || true

COPY greeter/src ./greeter/src
COPY hello/src ./hello/src
RUN ./gradlew :${MODULE}:jar --no-daemon -q

# ---- Stage 2: JRE + non-root user + one jar ----
FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app

RUN useradd --system --uid 1001 app
USER app

COPY --from=build /workspace/${MODULE}/build/libs/app.jar app.jar

EXPOSE 8080 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
