#!/bin/bash
set -e

# Script to build the project, push to local registry, and start docker-compose
# Combines functionality from build.sh and publish-docker.sh scripts

# Default registry port
PORT=5000

# Parse command line arguments
while [[ $# -gt 0 ]]; do
  key="$1"
  case $key in
    --port)
      PORT="$2"
      shift
      shift
      ;;
    --help)
      echo "Usage: ./build-and-run-local.sh [options]"
      echo ""
      echo "Options:"
      echo "  --port PORT         Specify the port for local registry (default: 5000)"
      echo "  --help              Show this help message"
      exit 0
      ;;
    *)
      echo "Unknown option: $key"
      exit 1
      ;;
  esac
done

echo "===== Step 1: Building the JSON Stream Faker Service ====="
# Run the build script to create the application jar and Docker image
./build.sh

echo "===== Step 2: Pushing Docker image to local registry ====="
# Check if local registry is running, if not start it
if ! docker ps | grep -q "registry:2"; then
  echo "Local registry not running. Starting it..."
  
  # Check if port is already in use
  if lsof -i ":$PORT" > /dev/null 2>&1; then
    echo "Warning: Port $PORT is already in use."
    echo "You can specify a different port with --port option."
    echo "Attempting to start the registry anyway..."
  fi
  
  docker run -d -p $PORT:5000 --name registry registry:2
  
  # Check if registry started successfully
  if ! docker ps | grep -q "registry:2"; then
    echo "Failed to start local registry. Port $PORT may be in use."
    echo "Try using a different port with the --port option."
    exit 1
  fi
fi

# Tag and push the image to the local registry
LOCAL_IMAGE="localhost:$PORT/jsonstreamfaker:latest"
echo "Tagging image as $LOCAL_IMAGE"
docker tag jsonstreamfaker:latest $LOCAL_IMAGE

echo "Pushing image to local registry"
docker push $LOCAL_IMAGE

echo "===== Step 3: Starting services with Docker Compose ====="
# Using the environment variable to pass the registry port to docker-compose
export REGISTRY_PORT=$PORT

# Go to the examples directory and run docker-compose
cd "$(dirname "$0")"
docker compose -f ./examples/docker-compose-local-registry.yml up -d

echo "===== All steps completed successfully! ====="
echo "JSON Stream Faker is now running at http://localhost:8085"
echo "Kafka UI is available at http://localhost:8080"
echo ""
echo "To stop the services, run:"
echo "docker compose -f ./examples/docker-compose-local-registry.yml down"