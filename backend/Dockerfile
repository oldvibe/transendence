# syntax=docker/dockerfile:1.7

# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the POM + wrapper first so a POM-only change doesn't invalidate the source
# layer, then build with a BuildKit cache mount: the local Maven repository
# (~/.m2) survives across image rebuilds, so a changed pom.xml re-downloads only
# what actually changed (seconds, not minutes). The explicit cache id replaces
# any bad cache left by older builds; locking prevents concurrent BuildKit builds
# from corrupting Maven's local repository.
COPY pom.xml ./
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw

COPY src src
RUN --mount=type=cache,id=atlas-api-maven-3.9.16,target=/root/.m2,sharing=locked \
    ./mvnw -B -ntp package -DskipTests

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/atlas-api-*.jar app.jar
EXPOSE 8080
# Flyway migrations run automatically on startup (spring-boot-starter-flyway).
ENTRYPOINT ["java", "-jar", "app.jar"]
