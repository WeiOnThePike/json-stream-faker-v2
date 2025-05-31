#!/bin/bash
set -e

# Script to build the project, push to local registry, and start docker-compose
# Uses build-all.sh for building and publish-docker.sh for pushing to registry

# Default registry port
PORT=5000
SKIP_BUILD=false

# Parse command line arguments
while [[ $# -gt 0 ]]; do
  key="$1"
  case $key in
    --port)
      PORT="$2"
      shift
      shift
      ;;
    --skip-build)
      SKIP_BUILD=true
      shift
      ;;
    --help)
      echo "Usage: ./build-and-run-local.sh [options]"
      echo ""
      echo "Options:"
      echo "  --port PORT         Specify the port for local registry (default: 5000)"
      echo "  --skip-build        Skip the build step if images are already built"
      echo "  --help              Show this help message"
      exit 0
      ;;
    *)
      echo "Unknown option: $key"
      exit 1
      ;;
  esac
done

if [ "$SKIP_BUILD" = false ]; then
  echo "===== Step 1: Building both backend and frontend ====="
  # Run the build-all script to create the application jars and Docker images
  ./build-all.sh
else
  echo "===== Step 1: Skipping build (--skip-build flag used) ====="
  # Check if images exist
  if [[ "$(docker images -q jsonstreamfaker:latest 2> /dev/null)" == "" ]]; then
    echo "Warning: Backend image 'jsonstreamfaker:latest' not found."
    echo "Consider removing --skip-build flag to build the images."
  fi
  
  if [[ "$(docker images -q jsonstreamfaker-ui:latest 2> /dev/null)" == "" ]]; then
    echo "Warning: Frontend image 'jsonstreamfaker-ui:latest' not found."
    echo "Consider removing --skip-build flag to build the images."
  fi
fi

echo "===== Step 2: Pushing Docker images to local registry ====="
# Use publish-docker.sh to push both images to local registry
# First, check if local registry is running, if not start it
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

# Use publish-docker.sh to push both images to the local registry
echo "Pushing both Docker images to local registry at localhost:$PORT"
./publish-docker.sh --local --port $PORT

echo "===== Step 3: Starting services with Docker Compose ====="
# Using the environment variable to pass the registry port to docker-compose
export REGISTRY_PORT=$PORT

# Go to the examples directory and run docker-compose
cd "$(dirname "$0")"
docker compose -f ./examples/docker-compose-local-registry.yml up -d

echo "===== All steps completed successfully! ====="
echo "JSON Stream Faker is now running:"
echo "- Backend API: http://localhost:8085/api/schemas"
echo "- Frontend UI: http://localhost:4000"
echo "- Kafka UI: http://localhost:8080"
echo ""
echo "To stop the services, run:"
echo "docker compose -f ./examples/docker-compose-local-registry.yml down"