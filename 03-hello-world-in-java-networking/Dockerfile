# syntax=docker/dockerfile:1
# One Dockerfile for both services. Pick the module at build time:
#   docker build --build-arg MODULE=greeter -t greeter .
#   docker build --build-arg MODULE=hello   -t hello .
ARG MODULE=hello

# ---- Stage 1: build the chosen module's jar ----
FROM eclipse-temurin:21-jdk AS build
ARG MODULE
WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY greeter/build.gradle ./greeter/
COPY hello/build.gradle ./hello/
# Build files first: Gradle downloads (and Docker caches) the dependencies before any source is copied.
RUN ./gradlew :${MODULE}:dependencies --no-daemon -q || true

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
