# JSON Stream Faker SDK

A Java SDK for interacting with the JSON Stream Faker backend API. This SDK provides a simple and type-safe way to manage schemas, control data generation, and configure the JSON Stream Faker service programmatically.

## Features

- **Schema Management**: Create, read, update, and delete schemas
- **Generator Control**: Start, pause, and stop data generation
- **Configuration Management**: Update Kafka properties and get service configuration
- **Type Safety**: Strongly typed models and responses
- **Error Handling**: Comprehensive exception handling with HTTP status codes
- **Configurable**: Flexible configuration for different environments
- **Async Ready**: Built with OkHttp for efficient HTTP communication

## Installation

### Maven

Add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.github.smartnose</groupId>
    <artifactId>json-stream-faker-sdk</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle

Add the following to your `build.gradle`:

```gradle
dependencies {
    implementation 'com.github.smartnose:json-stream-faker-sdk:1.0.0'
}
```

## Quick Start

### Basic Usage

```java
import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClient;
import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClientFactory;
import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;

// Create a client with default configuration (localhost:8080)
JsonStreamFakerClient client = JsonStreamFakerClientFactory.createDefault();

// Or create a client for a specific URL
JsonStreamFakerClient client = JsonStreamFakerClientFactory.create("http://your-server:8080");

// Create a new schema
CreateSchemaRequest request = CreateSchemaRequest.builder()
    .schemaName("user-events")
    .kafkaTopic("user-topic")
    .schemaContent("{\"type\":\"object\",\"properties\":{\"userId\":{\"type\":\"string\"},\"action\":{\"type\":\"string\"}}}")
    .batchSize(10)
    .intervalMs(1000)
    .autoStart(true)
    .addGenerationTimestamp(true)
    .timestampFieldName("timestamp")
    .build();

SchemaDetail schema = client.createSchema(request);
System.out.println("Created schema: " + schema.getId());

// List all schemas
var schemas = client.getAllSchemas();
schemas.forEach(s -> System.out.println("Schema: " + s.getSchemaName()));

// Get a specific schema
SchemaDetail detail = client.getSchema(schema.getId());
System.out.println("Schema content: " + detail.getSchemaContent());

// Control the generator
client.startSchema(schema.getId());
client.pauseSchema(schema.getId());
client.stopSchema(schema.getId());

// Clean up
client.close();
```

### Advanced Configuration

```java
import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerConfig;
import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClient;

// Custom configuration
JsonStreamFakerConfig config = JsonStreamFakerConfig.builder()
    .baseUrl("https://api.example.com")
    .connectTimeout(15000)  // 15 seconds
    .readTimeout(30000)     // 30 seconds
    .writeTimeout(30000)    // 30 seconds
    .apiKey("your-api-key")
    .apiKeyHeader("Authorization")
    .build();

JsonStreamFakerClient client = new JsonStreamFakerClient(config);
```

### Error Handling

```java
import com.github.smartnose.jsonstreamfaker.sdk.exception.JsonStreamFakerException;
import com.github.smartnose.jsonstreamfaker.sdk.exception.ApiClientException;
import com.github.smartnose.jsonstreamfaker.sdk.exception.ApiServerException;

try {
    SchemaDetail schema = client.getSchema("nonexistent-id");
} catch (ApiClientException e) {
    // Handle 4xx errors (client errors)
    System.err.println("Client error: " + e.getMessage() + " (Status: " + e.getStatusCode() + ")");
} catch (ApiServerException e) {
    // Handle 5xx errors (server errors)
    System.err.println("Server error: " + e.getMessage() + " (Status: " + e.getStatusCode() + ")");
} catch (JsonStreamFakerException e) {
    // Handle other errors
    System.err.println("Error: " + e.getMessage());
}
```

## API Reference

### JsonStreamFakerClient

The main client class for interacting with the JSON Stream Faker API.

#### Schema Management

- `List<Schema> getAllSchemas()` - Get all schemas
- `SchemaDetail getSchema(String id)` - Get a specific schema by ID
- `SchemaDetail createSchema(CreateSchemaRequest request)` - Create a new schema
- `ApiResponse deleteSchema(String id)` - Delete a schema

#### Generator Control

- `ApiResponse startSchema(String id)` - Start data generation for a schema
- `ApiResponse pauseSchema(String id)` - Pause data generation for a schema
- `ApiResponse stopSchema(String id)` - Stop data generation for a schema

#### Configuration

- `Map<String, Object> getConfig()` - Get service configuration
- `ApiResponse updateKafkaProperties(Map<String, String> properties)` - Update Kafka properties

### Models

#### CreateSchemaRequest

Builder pattern for creating schema requests:

```java
CreateSchemaRequest request = CreateSchemaRequest.builder()
    .schemaName("schema-name")              // Required
    .kafkaTopic("kafka-topic")              // Required
    .schemaContent("JSON schema content")    // Required
    .batchSize(10)                          // Optional, default batch size
    .intervalMs(1000)                       // Optional, default interval
    .autoStart(false)                       // Optional, default false
    .addGenerationTimestamp(true)           // Optional, default false
    .timestampFieldName("timestamp")        // Optional, default "timestamp"
    .build();
```

#### Schema

Basic schema information:
- `String getId()`
- `String getSchemaName()`
- `String getKafkaTopic()`
- `boolean isActive()`
- `boolean isPaused()`
- `long getMessageCount()`
- `int getBatchSize()`
- `int getIntervalMs()`

#### SchemaDetail

Extended schema information (extends Schema):
- `String getSchemaContent()`
- `boolean isAddGenerationTimestamp()`
- `String getTimestampFieldName()`

## Configuration

### JsonStreamFakerConfig

Configuration builder for the client:

```java
JsonStreamFakerConfig config = JsonStreamFakerConfig.builder()
    .baseUrl("http://localhost:8080")      // Base URL of the service
    .connectTimeout(10000)                 // Connection timeout in milliseconds
    .readTimeout(30000)                    // Read timeout in milliseconds
    .writeTimeout(30000)                   // Write timeout in milliseconds
    .apiKey("your-api-key")               // Optional API key
    .apiKeyHeader("X-API-Key")            // API key header name
    .build();
```

## Publishing to GitHub Packages

This SDK is configured to be published to GitHub Packages. To publish:

1. Set up authentication in your `gradle.properties` or environment variables:
   ```properties
   gpr.user=your-github-username
   gpr.key=your-github-token
   ```

2. Run the publish task:
   ```bash
   ./gradlew publish
   ```

## Building from Source

```bash
# Clone the repository
git clone https://github.com/smartnose/json-stream-faker-v2.git
cd json-stream-faker-v2

# Build the SDK
./gradlew :json-stream-faker-sdk:build

# Run tests
./gradlew :json-stream-faker-sdk:test

# Build and install to local repository
./gradlew :json-stream-faker-sdk:publishToMavenLocal
```

## Requirements

- Java 17 or higher
- JSON Stream Faker backend service

## License

This project is licensed under the MIT License - see the [LICENSE](../LICENSE) file for details.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for your changes
5. Run the test suite
6. Submit a pull request

## Support

For issues and questions:
- Open an issue on [GitHub](https://github.com/smartnose/json-stream-faker-v2/issues)
- Check the [main project documentation](../README.md)

## Contract Testing

The SDK includes comprehensive contract tests to ensure compatibility between the server API and client expectations. These tests help prevent server/client contract mismatches that could cause runtime errors.

### Contract Verification

The SDK automatically validates that:

1. **Request Compatibility**: SDK requests can be processed by the server
2. **Response Compatibility**: Server responses can be deserialized by the SDK  
3. **Field Mapping Consistency**: All fields are correctly mapped between DTOs and models

### Recent Contract Fix

**Issue**: The server's `POST /api/schemas` endpoint originally returned a simple Map with "id" and "message" fields, but the SDK expected a full `SchemaDetail` object.

**Fix**: Updated the server to return a proper `SchemaDetailDto` object that matches the SDK's `SchemaDetail` model structure.

**Prevention**: Added contract tests that run during CI/CD to catch such mismatches early.

### Running Contract Tests

Contract tests run automatically during the build process. To run them manually:

```bash
# Run server-side contract tests
./gradlew test --tests "*ContractTest*"

# Run SDK-side integration tests
./gradlew :json-stream-faker-sdk:test --tests "*IntegrationTest*"
```
