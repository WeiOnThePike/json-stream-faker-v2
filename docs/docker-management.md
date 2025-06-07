# Docker Image Management Guide

This guide explains how to build, run, and publish Docker images for the JSON Stream Faker application, which consists of a Spring Boot backend service and a React frontend.

## Building Docker Images

### Using the All-in-One Script

The easiest way to build both Docker images is to use the `build-all.sh` script:

```bash
./build-all.sh
```

This script will:
1. Build the Spring Boot backend application
2. Build the React frontend application
3. Create Docker images for both components:
   - `jsonstreamfaker:latest` - Backend image
   - `jsonstreamfaker-ui:latest` - Frontend image

### Building Images Separately

#### Backend Image

```bash
# Build the Java application first
./gradlew clean bootJar

# Build the Docker image
docker build -t jsonstreamfaker:latest .
```

#### Frontend Image

```bash
cd admin-ui

# Install dependencies and build the React app
npm install
npm run build

# Build the Docker image
docker build -t jsonstreamfaker-ui:latest .
```

## Running Docker Containers

### Running Individual Containers

#### Backend Container

```bash
docker run -p 8085:8085 jsonstreamfaker:latest
```

Environment variables can be passed to configure the application:

```bash
docker run -p 8085:8085 \
  -e "SPRING_PROFILES_ACTIVE=sse" \
  -e "KAFKA_BOOTSTRAP_SERVERS=localhost:9092" \
  jsonstreamfaker:latest
```

#### Frontend Container

```bash
# Using port 4000 to avoid conflicts with local React development server
docker run -p 4000:80 jsonstreamfaker-ui:latest
```

You can configure the frontend container with environment variables:

```bash
docker run -p 4000:80 \
  -e "REACT_APP_API_URL=http://localhost:8085" \
  jsonstreamfaker-ui:latest
```

### Using Docker Compose

A complete Docker Compose setup is provided in the `examples` directory:

```bash
cd examples
docker-compose up -d
```

This will start:
- Zookeeper
- Kafka
- Backend service
- Frontend UI
- (Optional) Kafka UI for monitoring

## Publishing Docker Images

The `publish-docker.sh` script provides an easy way to publish both Docker images to a registry.

### Basic Publishing

```bash
# Publish both images to Docker Hub (will prompt for password)
./publish-docker.sh --username yourusername
```

### Advanced Publishing Options

```bash
# Publish with specific version tag
./publish-docker.sh --version 1.2.3 --username yourusername

# Publish to a custom registry
./publish-docker.sh --registry registry.example.com --username yourusername

# Publish only backend image
./publish-docker.sh --backend-only --username yourusername

# Publish only frontend image
./publish-docker.sh --frontend-only --username yourusername

# Publish to a local registry
./publish-docker.sh --local --port 5000
```

### Full Options Reference

```
--version VERSION       Specify the version tag (default: latest)
--registry URL          Specify the registry URL (default: none for Docker Hub)
--backend-repo REPO     Specify the backend repository name (default: jsonstreamfaker)
--frontend-repo REPO    Specify the frontend repository name (default: jsonstreamfaker-ui)
--username USER         Specify the registry username
--password PASS         Specify the registry password
--local                 Push to local registry (defaults to localhost:5000)
--port PORT             Specify the port for local registry (default: 5000)
--backend-only          Push only the backend image
--frontend-only         Push only the frontend image
--help                  Show help message
```

## Docker Compose Configuration

### Standard Configuration

The standard Docker Compose configuration (`examples/docker-compose.yml`) includes:

```yaml
services:
  zookeeper:
    image: confluentinc/cp-zookeeper:latest
    # ...configuration...
  
  kafka:
    image: confluentinc/cp-kafka:latest
    # ...configuration...
  
  streamfaker-backend:
    image: jsonstreamfaker:latest
    # ...configuration...
  
  admin-ui:
    image: jsonstreamfaker-ui:latest
    # ...configuration...
  
  kafka-ui:
    image: provectuslabs/kafka-ui:latest
    # ...configuration...
```

### Local Registry Configuration

For pushing to a local registry, you can use the provided `examples/docker-compose-local-registry.yml`:

```bash
cd examples
docker-compose -f docker-compose-local-registry.yml up -d
```

## Testing Docker Images

You can verify that the Docker images work correctly by:

1. Running the containers individually:
   ```bash
   docker run -p 8085:8085 jsonstreamfaker:latest
   docker run -p 4000:80 jsonstreamfaker-ui:latest
   ```

2. Accessing the application:
   - Backend API: http://localhost:8085/api/schemas
   - Frontend UI: http://localhost:4000

## Best Practices

1. Always tag your images with meaningful version numbers for production deployments
2. Use the SSE profile for better Server-Sent Events performance
3. Configure proper network settings when running in production
4. Consider using Docker volumes for persistent data if needed
