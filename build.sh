#!/bin/bash
set -e

echo "Building JSON Stream Faker Service..."

# Check if we have gradle installed
if command -v gradle &> /dev/null; then
    echo "Building with local Gradle installation"
    gradle build
    gradle clean bootJar
elif [ -f "./gradlew" ]; then
    echo "Building with Gradle wrapper"
    ./gradlew build
    ./gradlew clean bootJar
else
    echo "Gradle not found and no wrapper available."
    echo "Please install Gradle or run this in an environment with Gradle available."
    exit 1
fi

# Check if we have Docker installed
if command -v docker &> /dev/null; then
    echo "Building Docker image..."
    docker build -t jsonstreamfaker:latest .
    
    echo "Build complete! You can run the container with:"
    echo "docker run -p 8080:8080 jsonstreamfaker:latest"
else
    echo "Docker not found. Skipping Docker image build."
    echo "To run the application directly:"
    echo "java -jar build/libs/json-stream-faker-1.0-SNAPSHOT.jar"
fi