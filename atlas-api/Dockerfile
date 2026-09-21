# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the Maven wrapper + POM first so dependency downloads are cached
# independently of source changes.
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Build the runnable jar (tests run in CI, not in the image build).
COPY src src
RUN ./mvnw -B -q package -DskipTests

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/atlas-api-*.jar app.jar
EXPOSE 8080
# Flyway migrations run automatically on startup (spring-boot-starter-flyway).
ENTRYPOINT ["java", "-jar", "app.jar"]
