# syntax=docker/dockerfile:1

# ---- Stage 1: build the jar inside a container, so nobody needs Java installed ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Copy only the build files first: Docker caches this layer, so dependencies are
# downloaded again only when build.gradle.kts changes, not on every code change.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
RUN ./gradlew dependencies --no-daemon -q || true

COPY src ./src
RUN ./gradlew shadowJar --no-daemon -q

# ---- Stage 2: the image we actually ship: a JRE, a non-root user, one jar ----
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --uid 1001 app
USER app

COPY --from=build /workspace/build/libs/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
