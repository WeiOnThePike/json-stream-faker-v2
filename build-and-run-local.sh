#!/bin/bash
set -e

# Script to build the project, push to local registry, and start docker-compose
# Combines functionality from build.sh and publish-docker.sh scripts

echo "===== Step 1: Building the JSON Stream Faker Service ====="
# Run the build script to create the application jar and Docker image
./build.sh

echo "===== Step 2: Pushing Docker image to local registry ====="
# Check if local registry is running, if not start it
if ! docker ps | grep -q "registry:2"; then
  echo "Local registry not running. Starting it..."
  docker run -d -p 5000:5000 --name registry registry:2
fi

# Tag and push the image to the local registry
LOCAL_IMAGE="localhost:5000/jsonstreamfaker:latest"
echo "Tagging image as $LOCAL_IMAGE"
docker tag jsonstreamfaker:latest $LOCAL_IMAGE

echo "Pushing image to local registry"
docker push $LOCAL_IMAGE

echo "===== Step 3: Starting services with Docker Compose ====="
# Go to the examples directory and run docker-compose
cd "$(dirname "$0")"
docker compose -f ./examples/docker-compose-local-registry.yml up -d

echo "===== All steps completed successfully! ====="
echo "JSON Stream Faker is now running at http://localhost:8085"
echo "Kafka UI is available at http://localhost:8080"
echo ""
echo "To stop the services, run:"
echo "docker-compose -f ./examples/docker-compose-local-registry.yml down"