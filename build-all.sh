#!/bin/bash
set -e

echo "===================================================="
echo "Building JSON Stream Faker (Backend and Frontend)..."
echo "===================================================="

# Build backend
echo -e "\n[1/3] Building backend service..."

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

# Build frontend
echo -e "\n[2/3] Building frontend application..."
if [ -d "admin-ui" ]; then
    cd admin-ui
    
    # Check if npm is installed
    if command -v npm &> /dev/null; then
        echo "Installing frontend dependencies..."
        npm install
        
        echo "Building frontend production assets..."
        npm run build
        
        cd ..
    else
        echo "npm not found. Skipping frontend build."
        cd ..
    fi
else
    echo "admin-ui directory not found, skipping frontend build."
fi

# Build Docker images
echo -e "\n[3/3] Building Docker images..."
if command -v docker &> /dev/null; then
    echo "Building backend Docker image: jsonstreamfaker:latest"
    docker build -t jsonstreamfaker:latest .
    
    if [ -d "admin-ui" ]; then
        echo "Building frontend Docker image: jsonstreamfaker-ui:latest"
        cd admin-ui
        docker build -t jsonstreamfaker-ui:latest .
        cd ..
    fi
    
    echo -e "\n✅ All Docker images built successfully!"
    echo -e "\nYou can run the application using Docker Compose:"
    echo "  cd examples && docker-compose up -d"
    echo -e "\nOr run the containers individually:"
    echo "  docker run -p 8085:8085 jsonstreamfaker:latest"
    echo "  docker run -p 4000:80 jsonstreamfaker-ui:latest"
    echo -e "\nOr use the convenience script:"
    echo "  ./run-containers.sh"
else
    echo "Docker not found. Skipping Docker image build."
    echo -e "\n✅ Build completed without Docker images."
    echo -e "\nTo run the application locally:"
    echo "  Backend: java -jar build/libs/json-stream-faker-*.jar"
    echo "  Frontend: cd admin-ui && npm start"
fi

echo -e "\n===================================================="
echo "Build process completed!"
echo "===================================================="
