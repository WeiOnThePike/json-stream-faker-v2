# Use Java 21 instead of Java 17 to match the compilation version
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the jar file
COPY build/libs/json-stream-faker-*.jar /app/json-stream-faker.jar

# Create a directory for schemas and config files
RUN mkdir -p /app/schemas /app/config

# Set default environment variables
ENV SPRING_PROFILES_ACTIVE=prod
ENV SERVER_PORT=8085

# Expose the application port
EXPOSE 8085

# Set the entrypoint to run the Spring Boot application
ENTRYPOINT ["java", "-jar", "/app/json-stream-faker.jar"]