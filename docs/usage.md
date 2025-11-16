# JSON Stream Faker - Usage Guide

This guide provides comprehensive instructions for using the JSON Stream Faker service, including building, deploying, and monitoring the application.

## Table of Contents

1. [Overview](#overview)
2. [Building and Running](#building-and-running)
   - [Building the Application](#building-the-application)
   - [Running with Docker](#running-with-docker)
   - [Running with Local Registry](#running-with-local-registry)
3. [Monitoring](#monitoring)
   - [Health Checks](#health-checks)
4. [Data Streams](#data-streams)
   - [Creating Streams](#creating-streams)
   - [Managing Streams](#managing-streams)
5. [Configuration](#configuration)
   - [Schema Configuration](#schema-configuration)
   - [Kafka Configuration](#kafka-configuration)
6. [Example Usage](#example-usage)

## Overview

JSON Stream Faker is a service that generates fake JSON data according to specified schemas and streams it to various destinations, including Kafka topics, files, or the console. It's useful for testing, development, and demonstration purposes.

## Building and Running

### Building the Application

To build the application, you can use the provided `build.sh` script:

```bash
./build.sh
```

This script:
1. Builds the Java application using Gradle (either local installation or the wrapper)
2. Creates a Docker image named `jsonstreamfaker:latest`

### Running with Docker

After building, you can run the application directly using Docker:

```bash
docker run -p 8085:8085 jsonstreamfaker:latest
```

Or you can use Docker Compose to start the service along with Kafka and Zookeeper:

```bash
docker-compose -f ./examples/docker-compose.yml up
```

### Running with Local Registry

For a complete local development setup including a local Docker registry, use the `build-and-run-local.sh` script:

```bash
./build-and-run-local.sh
```

This script:
1. Builds the application (runs `build.sh`)
2. Pushes the Docker image to a local registry at `localhost:5000`
3. Starts all services with Docker Compose using the `./examples/docker-compose-local-registry.yml` file

When the script completes, you'll have:
- JSON Stream Faker service running at http://localhost:8085
- Kafka UI available at http://localhost:8080

To stop the services:

```bash
docker-compose -f ./examples/docker-compose-local-registry.yml down
```

## Monitoring

### Health Checks

The application provides health endpoints through Spring Boot Actuator. You can use the `check-health.sh` script to monitor the health of the service:

```bash
./check-health.sh
```

This script provides various options:

- Basic health check: `./check-health.sh`
- Continuous monitoring: `./check-health.sh --watch` or `./check-health.sh -w`
- Custom settings: `./check-health.sh --host json-stream-faker --port 8085 --interval 10`
- Raw JSON output: `./check-health.sh --json`

Full options list:

```
Usage: ./check-health.sh [options]

Options:
  --host HOST       Specify the host (default: localhost)
  --port PORT       Specify the port (default: 8085)
  --endpoint PATH   Specify the health endpoint path (default: /actuator/health)
  --json            Output raw JSON instead of formatted output
  --watch, -w       Continuously check health status
  --interval SEC    Seconds between health checks in watch mode (default: 5)
  --help, -h        Show this help message
```

## Data Streams

The JSON Stream Faker service allows you to create and manage data streams based on JSON schemas.

### Creating Streams

To simplify the process of setting up and starting data streams, use the `create-stream.sh` script:

```bash
./create-stream.sh --schema examples/person-schema.json --name person-stream
```

This script handles both uploading the schema and starting the data generation in one step.

**Basic Options:**
- `--schema FILE`: Path to the JSON schema file (required)
- `--name NAME`: Name for the stream (required)

**Advanced Options:**
- `--batch-size SIZE`: Number of records to generate per batch (default: 100)
- `--interval MS`: Milliseconds between batches (default: 1000)
- `--output TYPE`: Output destination - kafka, file, or console (default: kafka)
- `--output-param PARAM`: For Kafka: topic name, For file: file path
- `--host HOST`: Service host (default: localhost)
- `--port PORT`: Service port (default: 8085)

**Examples:**

Basic usage with Kafka output:
```bash
./create-stream.sh --schema examples/person-schema.json --name person-stream
```

Custom batch size and interval:
```bash
./create-stream.sh --schema examples/iot-sensor-schema.json --name sensors --batch-size 50 --interval 2000
```

Output to a file:
```bash
./create-stream.sh --schema examples/logs-schema.json --name logs --output file --output-param ./data/logs.json
```

The script uses `jq` (if available) to dynamically modify your schema file with the specified parameters before uploading it.

### Schema Validation

Before uploading a schema you can run a fail-fast validation using the provided helper script:

```bash
./validate-schema.sh --schema examples/person-schema.json
```

This command sends the schema to the `/api/schemas/validate` endpoint and reports structural errors without registering anything. The `create-stream.sh` script automatically runs this validation step and aborts if the schema payload is invalid.

To discover supported field types, semantic tags, and generator extensions programmatically, call the metadata endpoint:

```bash
curl http://localhost:8085/api/schemas/metadata | jq .
```

The response lists every admissible semantic tag, supported constraints, and the default generator configuration—handy for tooling or LLM prompts.

### Managing Streams

To stop a running stream:
```bash
curl -X POST http://localhost:8085/generation/stop?name=YOUR_STREAM_NAME
```

To list all registered schemas:
```bash
curl -X GET http://localhost:8085/schemas
```

To delete a schema:
```bash
curl -X DELETE http://localhost:8085/schemas/YOUR_SCHEMA_NAME
```

## Configuration

### Schema Configuration

The JSON Stream Faker service uses JSON schemas to define the structure and characteristics of the generated data. Example schemas are provided in the `examples/` directory:

- `person-schema.json`: Example schema for generating person data
- `iot-sensor-schema.json`: Example schema for generating IoT sensor data

To add your own schema, you can use the REST API provided by the service:

```bash
curl -X POST -H "Content-Type: application/json" -d @your-schema.json http://localhost:8085/schemas
```

### Kafka Configuration

When using Kafka as a destination for the generated data, you can configure the Kafka connection using the following:

- For local development: `examples/kafka-config.properties`
- For Docker environments: `examples/kafka-config-docker.properties`

The primary configuration parameter is the Kafka bootstrap servers, which can be set in the application configuration or overridden with the `KAFKA_BOOTSTRAP_SERVERS` environment variable.

## Example Usage

1. **Start the service with local registry**:
   ```bash
   ./build-and-run-local.sh
   ```

2. **Check the health status**:
   ```bash
   ./check-health.sh --watch
   ```

3. **Create and start a data stream**:
   ```bash
   ./create-stream.sh --schema examples/person-schema.json --name person-stream
   ```

4. **Check the Kafka UI** at http://localhost:8080 to see the generated messages

5. **Stop the stream when finished**:
   ```bash
   curl -X POST http://localhost:8085/generation/stop?name=person-stream
   ```

6. **Stop the services**:
   ```bash
   docker-compose -f ./examples/docker-compose-local-registry.yml down
   ```
