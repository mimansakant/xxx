# ---- Build stage: compile and package the service as an executable jar ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
# Tests, Checkstyle and PMD already run in CI (mvn clean verify), so the
# image build only packages the jar.
RUN mvn -B -ntp -DskipTests package

# ---- Run stage: small Java 21 runtime image ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/budget-service-*.jar /app/app.jar
# Starter data copied into the data folder the first time the service runs
COPY src/main/resources/data /app/seed-data
COPY deploy/docker-entrypoint.sh /app/docker-entrypoint.sh
RUN chmod +x /app/docker-entrypoint.sh

ENV BUDGET_DATA_DIR=/app/data
EXPOSE 8080
ENTRYPOINT ["/app/docker-entrypoint.sh"]
