# JSON Stream Faker Service

A Java service for generating and streaming fake JSON data according to multiple JSON schemas to multiple Kafka topics simultaneously. The service provides HTTP endpoints for managing schemas, monitoring status, and controlling data generation.

## Features

- Generate realistic fake data based on JSON Schema
- Support for multiple schemas simultaneously
- Stream data to multiple Kafka topics (one per schema)
- HTTP API for service management
- Control generation rate and batch size per schema
- Pause, resume, or stop individual generators
- Monitor event counts and status
- Containerized application for easy deployment

## Documentation

Detailed documentation is available in the `/docs` directory:

- [Usage Guide](docs/usage.md) - How to use the application
- [Build and Deployment Guide](docs/build-and-deployment.md) - Complete guide to building and deploying the application
- [Docker Management Guide](docs/docker-management.md) - Detailed information about Docker image management
- [SSE Connection Stability](docs/sse_connection_stability.md) - Information about Server-Sent Events implementation
- [MCP Server Guide](docs/mcp-server.md) - Integrate validation/metadata via Model Context Protocol

## Java SDK

This project includes a Java SDK for programmatic interaction with the JSON Stream Faker service. The SDK provides a type-safe, easy-to-use client library for managing schemas and controlling data generation.

### SDK Features
- **Type-safe API**: Strongly typed models and responses
- **Builder patterns**: Easy object construction with fluent APIs
- **Error handling**: Comprehensive exception handling with HTTP status codes
- **Schema templates**: Pre-built schema templates for common use cases
- **Configurable client**: Flexible configuration for different environments

### Quick SDK Usage
```java
import com.github.smartnose.jsonstreamfaker.sdk.*;
import com.github.smartnose.jsonstreamfaker.sdk.model.*;

// Create a client
JsonStreamFakerClient client = JsonStreamFakerClientFactory.createDefault();

// Create a schema
CreateSchemaRequest request = CreateSchemaRequest.builder()
    .schemaName("user-events")
    .kafkaTopic("users")
    .schemaContent("{\"type\":\"object\",\"properties\":{\"name\":{\"type\":\"string\",\"faker\":\"name.fullName\"}}}")
    .batchSize(10)
    .intervalMs(1000)
    .build();

SchemaDetail schema = client.createSchema(request);

// Start generating data
client.startSchema(schema.getId());
```

For complete SDK documentation, see [json-stream-faker-sdk/README.md](json-stream-faker-sdk/README.md).

### Building the SDK
```bash
# Build the SDK
./build-sdk.sh

# Or build with Gradle
./gradlew :json-stream-faker-sdk:build
```

## Running with Docker Compose

The easiest way to run the JSON Stream Faker Service along with Kafka is to use the provided docker-compose file:

```bash
# First build the application and Docker images
./build-all.sh
./build.sh

# Run the full stack with Docker Compose
cd examples
docker-compose up
```

This will start:
- Zookeeper
- Kafka
- JSON Stream Faker Service (accessible at http://localhost:8081)
- Kafka UI (accessible at http://localhost:8080)

## HTTP API Reference

### Schema Management

#### List all schemas
```
GET /api/schemas
```

#### Get a specific schema
```
GET /api/schemas/{id}
```

#### Add a new schema
```
POST /api/schemas
```

Example request body:
```json
{
  "schemaName": "personSchema",
  "kafkaTopic": "person-events",
  "schemaContent": "{ ... JSON schema content ... }",
  "batchSize": 100,
  "intervalMs": 1000,
  "autoStart": true
}
```

#### Validate a schema payload without registering it
```
POST /api/schemas/validate
```

Example request body:
```json
{
  "schemaContent": "{ ... JSON schema content ... }"
}
```

Example success response:
```json
{
  "valid": true,
  "errors": [],
  "schemaSummary": {
    "rootType": "object",
    "topLevelFieldCount": 5,
    "topLevelFields": ["id", "email", "ip", "device", "timestamp"]
  }
}
```

#### Retrieve supported schema metadata
```
GET /api/schemas/metadata
```

Example response snippet:
```json
{
  "types": [
    {
      "name": "string",
      "description": "Text field optionally bound to a semantic faker tag.",
      "supportedConstraints": ["minLength", "maxLength", "pattern", "enum", "format"],
      "attributes": {"supportsSemanticTags": true}
    }
  ],
  "semanticTags": [
    {
      "tag": "datetime",
      "appliesTo": "string",
      "description": "ISO-8601 datetime formatted by optional constraints",
      "attributes": {"constraints": ["format", "min", "max"]}
    }
  ]
}
```
Use this endpoint to programmatically discover admissible field definitions or to seed LLM prompts with authoritative examples.

#### Delete a schema
```
DELETE /api/schemas/{id}
```

### Schema Generator Control

#### Start a generator
```
POST /api/schemas/{id}/start
```

#### Pause a generator
```
POST /api/schemas/{id}/pause
```

#### Stop a generator
```
POST /api/schemas/{id}/stop
```

### Status and Configuration

#### Get status of all generators
```
GET /api/schemas/status
```

#### Get application configuration
```
GET /api/schemas/config
```

#### Update Kafka properties
```
POST /api/schemas/kafka-properties
```

Example request body:
```json
{
  "bootstrap.servers": "kafka:9092",
  "compression.type": "gzip"
}
```

## Schema Format

The service uses standard JSON Schema format with an additional `faker` property that specifies the semantic tag for a field. For example:

```json
{
  "firstName": {
    "type": "string",
    "faker": "firstName",
    "description": "Person's first name"
  }
}
```

### Supported Semantic Tags

#### String Types
- `name` - Full name
- `firstName` - First name
- `lastName` - Last name
- `email` - Email address
- `phoneNumber` - Phone number
- `address` - Full address
- `street` - Street address
- `city` - City name
- `state` - State or province
- `zipCode` - Postal code
- `country` - Country name
- `company` - Company name
- `uuid` - UUID
- `ipv4` - IPv4 address
- `ipv6` - IPv6 address
- `url` - URL
- `isbn` - ISBN
- `creditCard` - Credit card number

#### Number Types
- `age` - Age (integer)
- `year` - Year (integer)
- `month` - Month (1-12)
- `day` - Day (1-31)
- `price` - Price
- `latitude` - Latitude coordinate
- `longitude` - Longitude coordinate
- `percentage` - Percentage value (0-100)

## Building from Source

```bash
# Clone the repository
git clone https://github.com/smartnose/json-stream-faker.git
cd json-stream-faker

# Make the build script executable
chmod +x build.sh

# Build the application and Docker image
./build.sh
```

## License

This project is licensed under the MIT License - see the LICENSE file for details.
