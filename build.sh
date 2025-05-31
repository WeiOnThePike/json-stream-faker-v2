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
    echo "Building backend Docker image..."
    docker build -t jsonstreamfaker:latest .
    
    echo "Building frontend Docker image..."
    if [ -d "admin-ui" ]; then
        # Navigate to the admin-ui directory
        cd admin-ui
        # Build the frontend Docker image
        docker build -t jsonstreamfaker-ui:latest .
        # Return to the root directory
        cd ..
        echo "Frontend Docker image built successfully: jsonstreamfaker-ui:latest"
    else
        echo "admin-ui directory not found, skipping frontend Docker image build."
    fi
    
    echo "Build complete!"
    echo "You can run the containers with:"
    echo "docker run -p 8085:8085 jsonstreamfaker:latest"
    echo "docker run -p 3000:80 jsonstreamfaker-ui:latest"
    echo "Or use docker-compose from the examples directory:"
    echo "cd examples && docker-compose up -d"
else
    echo "Docker not found. Skipping Docker image build."
    echo "To run the application directly:"
    echo "java -jar build/libs/json-stream-faker-1.0-SNAPSHOT.jar"
    echo "And for the frontend:"
    echo "cd admin-ui && npm start"
fi