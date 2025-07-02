#!/bin/bash
set -e

# Script to publish the JSON Stream Faker Docker images (backend and frontend) to a repository
# Usage: ./publish-docker.sh [options]
#
# Options:
#   --version VERSION   Specify the version tag (default: latest)
#   --registry URL      Specify the registry URL (default: none for Docker Hub)
#   --backend-repo REPO Specify the backend repository name (default: jsonstreamfaker)
#   --frontend-repo REPO Specify the frontend repository name (default: jsonstreamfaker-ui)
#   --username USER     Specify the registry username
#   --password PASS     Specify the registry password (use environment variable instead for security)
#   --local             Push to local registry (defaults to localhost:5010)
#   --port PORT         Specify the port for local registry (default: 5010)
#   --backend-only      Push only the backend image
#   --frontend-only     Push only the frontend image
#   --help              Show this help message

VERSION="latest"
REGISTRY=""
BACKEND_REPOSITORY="jsonstreamfaker"
FRONTEND_REPOSITORY="jsonstreamfaker-ui"
USERNAME=""
PASSWORD=""
LOCAL=false
PORT=5010
BACKEND_ONLY=false
FRONTEND_ONLY=false

# Parse command line arguments
while [[ $# -gt 0 ]]; do
  key="$1"
  case $key in
    --version)
      VERSION="$2"
      shift
      shift
      ;;
    --registry)
      REGISTRY="$2"
      shift
      shift
      ;;
    --backend-repo)
      BACKEND_REPOSITORY="$2"
      shift
      shift
      ;;
    --frontend-repo)
      FRONTEND_REPOSITORY="$2"
      shift
      shift
      ;;
    --username)
      USERNAME="$2"
      shift
      shift
      ;;
    --password)
      PASSWORD="$2"
      shift
      shift
      ;;
    --local)
      LOCAL=true
      shift
      ;;
    --port)
      PORT="$2"
      shift
      shift
      ;;
    --backend-only)
      BACKEND_ONLY=true
      shift
      ;;
    --frontend-only)
      FRONTEND_ONLY=true
      shift
      ;;
    --help)
      echo "Usage: ./publish-docker.sh [options]"
      echo ""
      echo "Options:"
      echo "  --version VERSION       Specify the version tag (default: latest)"
      echo "  --registry URL          Specify the registry URL (default: none for Docker Hub)"
      echo "  --backend-repo REPO     Specify the backend repository name (default: jsonstreamfaker)"
      echo "  --frontend-repo REPO    Specify the frontend repository name (default: jsonstreamfaker-ui)"
      echo "  --username USER         Specify the registry username"
      echo "  --password PASS         Specify the registry password (use environment variable instead for security)"
      echo "  --local                 Push to local registry (defaults to localhost:5010)"
      echo "  --port PORT             Specify the port for local registry (default: 5010)"
      echo "  --backend-only          Push only the backend image"
      echo "  --frontend-only         Push only the frontend image"
      echo "  --help                  Show this help message"
      echo ""
      echo "NOTE: For Docker Hub, repository names should include your username (e.g., 'username/jsonstreamfaker')"
      echo "      To use a local registry instead, use the --local flag"
      exit 0
      ;;
    *)
      echo "Unknown option: $key"
      exit 1
      ;;
  esac
done

# Validate repository names for Docker Hub (when no registry is specified)
if [ -z "$REGISTRY" ] && [ "$LOCAL" != true ]; then
  if [[ "$FRONTEND_ONLY" == "false" ]] && [[ "$BACKEND_REPOSITORY" != *"/"* ]]; then
    echo "WARNING: Backend repository name '$BACKEND_REPOSITORY' doesn't include a username."
    echo "For Docker Hub, repository names should be in format 'username/repository-name'"
    echo "Example: --backend-repo smartnose/jsonstreamfaker"
    echo ""
    echo "Alternatives:"
    echo "  - Use --local to push to a local registry"
    echo "  - Specify --registry to use a different registry"
    echo "  - Add your username to the repository name"
    echo ""
    read -p "Continue anyway? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
      exit 1
    fi
  fi
  
  if [[ "$BACKEND_ONLY" == "false" ]] && [[ "$FRONTEND_REPOSITORY" != *"/"* ]]; then
    echo "WARNING: Frontend repository name '$FRONTEND_REPOSITORY' doesn't include a username."
    echo "For Docker Hub, repository names should be in format 'username/repository-name'"
    echo "Example: --frontend-repo smartnose/jsonstreamfaker-ui"
    echo ""
    echo "Alternatives:"
    echo "  - Use --local to push to a local registry"
    echo "  - Specify --registry to use a different registry"
    echo "  - Add your username to the repository name"
    echo ""
    read -p "Continue anyway? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
      exit 1
    fi
  fi
fi

# If not built yet, build the Docker images
if [[ "$FRONTEND_ONLY" == "false" ]] && [[ "$(docker images -q jsonstreamfaker:latest 2> /dev/null)" == "" ]]; then
  echo "Backend Docker image not found. Building it first..."
  ./build.sh
fi

if [[ "$BACKEND_ONLY" == "false" ]] && [[ -d "admin-ui" ]] && [[ "$(docker images -q jsonstreamfaker-ui:latest 2> /dev/null)" == "" ]]; then
  echo "Frontend Docker image not found. Building it first..."
  cd admin-ui && docker build -t jsonstreamfaker-ui:latest . && cd ..
fi

# Handle local registry
if [ "$LOCAL" = true ]; then
  REGISTRY="localhost:$PORT"
  REGISTRY_CONTAINER_NAME="registry-$PORT"
  echo "Publishing to local registry at $REGISTRY"
  
  # Check if local registry is running on the specified port
  if ! docker ps --filter "name=$REGISTRY_CONTAINER_NAME" --filter "status=running" | grep -q "$REGISTRY_CONTAINER_NAME"; then
    echo "Local registry not running on port $PORT. Starting it..."
    
    # Check if a stopped container with the same name exists and remove it
    if docker ps -a --filter "name=$REGISTRY_CONTAINER_NAME" | grep -q "$REGISTRY_CONTAINER_NAME"; then
      echo "Removing existing stopped registry container..."
      docker rm -f "$REGISTRY_CONTAINER_NAME"
    fi
    
    # Check if port is already in use
    if lsof -i ":$PORT" > /dev/null 2>&1; then
      echo "Warning: Port $PORT is already in use."
      echo "You can specify a different port with --port option."
      echo "Attempting to start the registry anyway..."
    fi
    
    docker run -d -p $PORT:5000 --name "$REGISTRY_CONTAINER_NAME" registry:2
    
    # Wait a moment for the registry to start
    sleep 2
    
    # Check if registry started successfully
    if ! docker ps --filter "name=$REGISTRY_CONTAINER_NAME" --filter "status=running" | grep -q "$REGISTRY_CONTAINER_NAME"; then
      echo "Failed to start local registry. Port $PORT may be in use."
      echo "Try using a different port with the --port option."
      exit 1
    fi
    
    echo "Local registry started successfully as container '$REGISTRY_CONTAINER_NAME'"
  else
    echo "Local registry is already running on port $PORT"
  fi
fi

# Login to registry if username is provided
if [ -n "$USERNAME" ]; then
  if [ -n "$PASSWORD" ]; then
    echo "Logging in to registry with provided credentials"
    echo "$PASSWORD" | docker login $REGISTRY -u $USERNAME --password-stdin
  elif [ -n "$DOCKER_PASSWORD" ]; then
    echo "Logging in to registry with credentials from environment variable"
    echo "$DOCKER_PASSWORD" | docker login $REGISTRY -u $USERNAME --password-stdin
  else
    echo "Logging in to registry (password will be prompted)"
    docker login $REGISTRY -u $USERNAME
  fi
fi

# Push the backend image
if [[ "$FRONTEND_ONLY" == "false" ]]; then
  # Set the full backend image name with registry if specified
  if [ -n "$REGISTRY" ]; then
    BACKEND_TARGET_IMAGE="$REGISTRY/$BACKEND_REPOSITORY:$VERSION"
  else
    BACKEND_TARGET_IMAGE="$BACKEND_REPOSITORY:$VERSION"
  fi

  echo "Tagging backend image as $BACKEND_TARGET_IMAGE"
  docker tag jsonstreamfaker:latest $BACKEND_TARGET_IMAGE

  echo "Pushing backend image to $BACKEND_TARGET_IMAGE"
  docker push $BACKEND_TARGET_IMAGE
  
  echo "Successfully published backend image to $BACKEND_TARGET_IMAGE"
fi

# Push the frontend image
if [[ "$BACKEND_ONLY" == "false" ]] && [[ -d "admin-ui" ]]; then
  # Set the full frontend image name with registry if specified
  if [ -n "$REGISTRY" ]; then
    FRONTEND_TARGET_IMAGE="$REGISTRY/$FRONTEND_REPOSITORY:$VERSION"
  else
    FRONTEND_TARGET_IMAGE="$FRONTEND_REPOSITORY:$VERSION"
  fi

  echo "Tagging frontend image as $FRONTEND_TARGET_IMAGE"
  docker tag jsonstreamfaker-ui:latest $FRONTEND_TARGET_IMAGE

  echo "Pushing frontend image to $FRONTEND_TARGET_IMAGE"
  docker push $FRONTEND_TARGET_IMAGE
  
  echo "Successfully published frontend image to $FRONTEND_TARGET_IMAGE"
fi

# If we logged in, log out for security
if [ -n "$USERNAME" ]; then
  if [ -n "$REGISTRY" ]; then
    docker logout $REGISTRY
  else
    docker logout
  fi
fi

if [[ "$FRONTEND_ONLY" == "true" ]]; then
  echo "Done! Frontend image published."
elif [[ "$BACKEND_ONLY" == "true" ]]; then
  echo "Done! Backend image published."
else
  echo "Done! Both backend and frontend images published."
fi