# Multi-stage build for optimal image size

# Stage 1: Build
FROM maven:3.8-openjdk-11-slim AS build
WORKDIR /app

# Copy pom.xml and download dependencies (cached layer)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source and build
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Runtime
FROM openjdk:11-jre-slim
WORKDIR /app

# Create non-root user
RUN groupadd -r parser && useradd -r -g parser parser

# Copy JAR from build stage
COPY --from=build /app/target/*.jar app.jar

# Copy configuration (can be overridden with volumes)
COPY src/main/resources/application.yml ./config/application.yml

# Create directories for configs and templates
RUN mkdir -p /app/config/client-configs /app/config/templates && \
    chown -R parser:parser /app

# Switch to non-root user
USER parser

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/api/parse/health || exit 1

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
CMD ["--spring.config.location=file:./config/application.yml"]
