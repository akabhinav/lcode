# Multi-stage build for optimized image size
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Copy pom files for dependency resolution
COPY pom.xml .
COPY common/pom.xml common/
COPY problem-service/pom.xml problem-service/
COPY executor-service/pom.xml executor-service/
COPY submission-service/pom.xml submission-service/
COPY leaderboard-service/pom.xml leaderboard-service/
COPY api-gateway/pom.xml api-gateway/

# Download dependencies
RUN mvn dependency:go-offline -B

# Copy source code
COPY common/src common/src
COPY problem-service/src problem-service/src
COPY executor-service/src executor-service/src
COPY submission-service/src submission-service/src
COPY leaderboard-service/src leaderboard-service/src
COPY api-gateway/src api-gateway/src

# Build application
RUN mvn clean package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Install Docker CLI for code execution
RUN apk add --no-cache docker-cli

# Copy JAR from build stage
COPY --from=build /app/api-gateway/target/*.jar app.jar

# Expose ports
EXPOSE 8080

# Enable virtual threads
ENV JAVA_TOOL_OPTIONS="-XX:+UseZGC -XX:MaxRAMPercentage=75.0"

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
