#!/bin/bash
# Run JSON Stream Faker containers with correct configurations
set -e

echo "===================================================="
echo "Starting JSON Stream Faker Docker Containers"
echo "===================================================="

# Check if Docker is installed
if ! command -v docker &> /dev/null; then
    echo "Error: Docker is not installed or not in PATH"
    exit 1
fi

# Check if images exist
if [[ "$(docker images -q jsonstreamfaker:latest 2> /dev/null)" == "" ]]; then
    echo "Error: Backend image 'jsonstreamfaker:latest' not found"
    echo "Please build the images first with ./build-all.sh"
    exit 1
fi

if [[ "$(docker images -q jsonstreamfaker-ui:latest 2> /dev/null)" == "" ]]; then
    echo "Error: Frontend image 'jsonstreamfaker-ui:latest' not found"
    echo "Please build the images first with ./build-all.sh"
    exit 1
fi

# Start backend container
echo "[1/2] Starting backend container..."
docker run -d --name jsf-backend \
    -p 8085:8085 \
    -e "SPRING_PROFILES_ACTIVE=sse" \
    jsonstreamfaker:latest

echo "Backend container started on port 8085"

# Start frontend container
echo "[2/2] Starting frontend container..."
docker run -d --name jsf-frontend \
    -p 4000:80 \
    jsonstreamfaker-ui:latest

echo "Frontend container started on port 4000"

echo "===================================================="
echo "JSON Stream Faker is now running!"
echo "Backend API: http://localhost:8085/api/schemas"
echo "Frontend UI: http://localhost:4000"
echo "===================================================="
echo ""
echo "To stop the containers:"
echo "  docker stop jsf-backend jsf-frontend"
echo "  docker rm jsf-backend jsf-frontend"
echo ""
echo "For logs:"
echo "  docker logs jsf-backend"
echo "  docker logs jsf-frontend"
