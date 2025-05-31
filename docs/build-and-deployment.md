# JSON Stream Faker - Build & Deployment Guide

This document provides information about building, running, and deploying the JSON Stream Faker application, which consists of a Spring Boot backend service and a React frontend.

## Table of Contents

1. [Project Overview](#project-overview)
2. [Building the Application](#building-the-application)
   - [Complete Build (Frontend & Backend)](#complete-build-frontend--backend)
   - [Backend-only Build](#backend-only-build)
3. [Running the Application](#running-the-application)
   - [Running Locally](#running-locally)
   - [Running with Docker](#running-with-docker)
4. [Docker Images](#docker-images)
   - [Building Docker Images](#building-docker-images)
   - [Publishing Docker Images](#publishing-docker-images)
5. [Docker Compose](#docker-compose)
6. [Server Configuration Options](#server-configuration-options)

## Project Overview

JSON Stream Faker is a tool that generates fake JSON data based on JSON schemas and streams it to Kafka topics in real-time. It consists of two main components:

- **Backend Service**: A Spring Boot application that handles JSON schema management, data generation, and Kafka integration.
- **Frontend Application**: A React-based admin UI that provides a user-friendly interface for managing schemas and viewing data generation statistics.

## Building the Application

### Complete Build (Frontend & Backend)

To build both the backend and frontend components in one step, use the `build-all.sh` script:

```bash
./build-all.sh
```

This script performs the following actions:
1. Builds the Spring Boot backend application using Gradle
2. Builds the React frontend application using npm
3. Creates Docker images for both components if Docker is installed

### Backend-only Build

To build only the backend component, use the `build.sh` script:

```bash
./build.sh
```

This script will:
1. Build the Spring Boot application using Gradle
2. Create a Docker image for the backend if Docker is installed
3. Optionally create a Docker image for the frontend if detected

## Running the Application

### Running Locally

#### Backend Service:

```bash
java -jar build/libs/json-stream-faker-*.jar
```

You can specify Spring profiles using the `SPRING_PROFILES_ACTIVE` environment variable:

```bash
SPRING_PROFILES_ACTIVE=prod java -jar build/libs/json-stream-faker-*.jar
```

For optimized SSE (Server-Sent Events) configuration, use:

```bash
SPRING_PROFILES_ACTIVE=sse java -jar build/libs/json-stream-faker-*.jar
```

#### Frontend Application:

In development mode:

```bash
cd admin-ui
npm start
```

For production build:

```bash
cd admin-ui
npm run build
```

Then serve the built files with a static file server.

### Running with Docker

#### Using individual containers:

Backend:
```bash
docker run -p 8085:8085 jsonstreamfaker:latest
```

Frontend:
```bash
# Using port 4000 to avoid conflicts with local development server
docker run -p 4000:80 jsonstreamfaker-ui:latest
```

> **Note**: Port 4000 is used for the frontend Docker container to avoid conflicts with the typical React development server port (3000). This allows you to run both the containerized frontend and a local development instance simultaneously.

## Docker Images

### Building Docker Images

The Docker images for both backend and frontend can be built using the `build-all.sh` script. If you only want to build the Docker images (assuming the applications are already built), you can use:

```bash
# Build backend Docker image
docker build -t jsonstreamfaker:latest .

# Build frontend Docker image
cd admin-ui
docker build -t jsonstreamfaker-ui:latest .
```

### Publishing Docker Images

To publish the Docker images to a registry, use the `publish-docker.sh` script:

```bash
./publish-docker.sh [options]
```

Options:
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

Examples:

```bash
# Publish both images to Docker Hub
./publish-docker.sh --username myusername

# Publish to a custom registry
./publish-docker.sh --registry myregistry.com --username myusername

# Publish only the backend image with a specific version
./publish-docker.sh --backend-only --version 1.2.3

# Publish to a local registry
./publish-docker.sh --local --port 5000
```

## Docker Compose

For ease of deployment, a Docker Compose configuration is provided in the `examples` directory:

```bash
cd examples
docker-compose up -d
```

This will start all the required services:
- Zookeeper
- Kafka
- Backend service
- Admin UI
- (Optional) Kafka UI

To stop all services:

```bash
cd examples
docker-compose down
```

## Server Configuration Options

The application provides several configuration profiles:

- **default**: Standard configuration for development
- **prod**: Production configuration with optimized settings
- **sse**: Configuration optimized for Server-Sent Events with longer timeouts and better connection handling

To use a specific profile, set the `SPRING_PROFILES_ACTIVE` environment variable:

```bash
# In Docker:
docker run -e "SPRING_PROFILES_ACTIVE=sse" -p 8085:8085 jsonstreamfaker:latest

# With docker-compose:
# Edit the docker-compose.yml file to include:
# environment:
#   SPRING_PROFILES_ACTIVE: sse
```

---

For more information, please refer to the [usage documentation](docs/usage.md) and [SSE connection stability documentation](docs/sse_connection_stability.md).
