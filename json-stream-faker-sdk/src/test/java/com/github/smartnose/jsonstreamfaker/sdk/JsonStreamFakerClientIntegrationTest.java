package com.github.smartnose.jsonstreamfaker.sdk;

import com.github.smartnose.jsonstreamfaker.sdk.exception.JsonStreamFakerException;
import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.Schema;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests that run against a real JSON Stream Faker instance.
 * These tests are only enabled when the system property 'integration.tests.enabled' is set to 'true'.
 * 
 * To run these tests:
 * 1. Start the JSON Stream Faker backend service
 * 2. Run: ./gradlew :json-stream-faker-sdk:test -Dintegration.tests.enabled=true
 */
@EnabledIfSystemProperty(named = "integration.tests.enabled", matches = "true")
class JsonStreamFakerClientIntegrationTest {

    private JsonStreamFakerClient client;
    private static final String TEST_SCHEMA_NAME = "sdk-integration-test-schema";

    @BeforeEach
    void setUp() {
        // Use the default configuration (localhost:8080)
        client = JsonStreamFakerClientFactory.createDefault();
    }

    @Test
    void testFullWorkflow() throws Exception {
        try {
            // Clean up any existing test schemas first
            cleanupTestSchemas();

            // Test 1: Get initial schemas count
            List<Schema> initialSchemas = client.getAllSchemas();
            int initialCount = initialSchemas.size();

            // Test 2: Create a new schema
            String schemaContent = """
                {
                  "type": "object",
                  "properties": {
                    "id": {
                      "type": "string",
                      "faker": "uuid"
                    },
                    "name": {
                      "type": "string",
                      "faker": "name.fullName"
                    },
                    "email": {
                      "type": "string",
                      "faker": "internet.emailAddress"
                    },
                    "age": {
                      "type": "integer",
                      "minimum": 18,
                      "maximum": 65
                    }
                  },
                  "required": ["id", "name", "email", "age"]
                }
                """;

            CreateSchemaRequest request = CreateSchemaRequest.builder()
                    .schemaName(TEST_SCHEMA_NAME)
                    .kafkaTopic("integration-test-topic")
                    .schemaContent(schemaContent)
                    .batchSize(3)
                    .intervalMs(1000)
                    .autoStart(false)
                    .addGenerationTimestamp(true)
                    .timestampFieldName("generatedAt")
                    .build();

            SchemaDetail createdSchema = client.createSchema(request);
            assertNotNull(createdSchema);
            assertNotNull(createdSchema.getId());
            assertEquals(TEST_SCHEMA_NAME, createdSchema.getSchemaName());
            assertEquals("integration-test-topic", createdSchema.getKafkaTopic());
            assertEquals(3, createdSchema.getBatchSize());
            assertEquals(1000, createdSchema.getIntervalMs());
            assertTrue(createdSchema.isAddGenerationTimestamp());
            assertEquals("generatedAt", createdSchema.getTimestampFieldName());
            assertFalse(createdSchema.isActive());

            String schemaId = createdSchema.getId();

            // Test 3: Verify schema appears in list
            List<Schema> schemasAfterCreate = client.getAllSchemas();
            assertEquals(initialCount + 1, schemasAfterCreate.size());
            assertTrue(schemasAfterCreate.stream()
                    .anyMatch(s -> TEST_SCHEMA_NAME.equals(s.getSchemaName())));

            // Test 4: Get the specific schema
            SchemaDetail retrievedSchema = client.getSchema(schemaId);
            assertNotNull(retrievedSchema);
            assertEquals(schemaId, retrievedSchema.getId());
            assertEquals(TEST_SCHEMA_NAME, retrievedSchema.getSchemaName());
            assertNotNull(retrievedSchema.getSchemaContent());

            // Test 5: Start the schema
            var startResponse = client.startSchema(schemaId);
            assertTrue(startResponse.isSuccess());

            // Wait a bit for some messages to be generated
            Thread.sleep(3000);

            // Test 6: Check that it's active and generating messages
            SchemaDetail activeSchema = client.getSchema(schemaId);
            assertTrue(activeSchema.isActive());
            assertFalse(activeSchema.isPaused());
            assertTrue(activeSchema.getMessageCount() > 0);

            // Test 7: Pause the schema
            var pauseResponse = client.pauseSchema(schemaId);
            assertTrue(pauseResponse.isSuccess());

            SchemaDetail pausedSchema = client.getSchema(schemaId);
            assertTrue(pausedSchema.isPaused());

            // Test 8: Resume the schema
            var resumeResponse = client.startSchema(schemaId);
            assertTrue(resumeResponse.isSuccess());

            SchemaDetail resumedSchema = client.getSchema(schemaId);
            assertFalse(resumedSchema.isPaused());

            // Test 9: Stop the schema
            var stopResponse = client.stopSchema(schemaId);
            assertTrue(stopResponse.isSuccess());

            SchemaDetail stoppedSchema = client.getSchema(schemaId);
            assertFalse(stoppedSchema.isActive());
            assertFalse(stoppedSchema.isPaused());

            // Test 10: Get configuration
            Map<String, Object> config = client.getConfig();
            assertNotNull(config);
            assertFalse(config.isEmpty());

            // Test 11: Clean up - delete the schema
            var deleteResponse = client.deleteSchema(schemaId);
            assertTrue(deleteResponse.isSuccess());

            // Test 12: Verify schema is deleted
            List<Schema> schemasAfterDelete = client.getAllSchemas();
            assertEquals(initialCount, schemasAfterDelete.size());
            assertFalse(schemasAfterDelete.stream()
                    .anyMatch(s -> TEST_SCHEMA_NAME.equals(s.getSchemaName())));

        } finally {
            // Ensure cleanup even if test fails
            cleanupTestSchemas();
            client.close();
        }
    }

    @Test
    void testErrorHandling() throws Exception {
        try {
            // Test getting non-existent schema
            assertThrows(JsonStreamFakerException.class, () -> {
                client.getSchema("non-existent-id");
            });

            // Test starting non-existent schema
            assertThrows(JsonStreamFakerException.class, () -> {
                client.startSchema("non-existent-id");
            });

            // Test deleting non-existent schema
            assertThrows(JsonStreamFakerException.class, () -> {
                client.deleteSchema("non-existent-id");
            });

        } finally {
            client.close();
        }
    }

    private void cleanupTestSchemas() {
        try {
            List<Schema> schemas = client.getAllSchemas();
            for (Schema schema : schemas) {
                if (schema.getSchemaName().contains("integration-test") || 
                    schema.getSchemaName().equals(TEST_SCHEMA_NAME)) {
                    try {
                        // Stop if active
                        if (schema.isActive()) {
                            client.stopSchema(schema.getId());
                        }
                        // Delete
                        client.deleteSchema(schema.getId());
                    } catch (Exception e) {
                        // Ignore cleanup errors
                        System.err.println("Failed to cleanup schema: " + schema.getId() + " - " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            // Ignore cleanup errors
            System.err.println("Failed to cleanup test schemas: " + e.getMessage());
        }
    }
}
