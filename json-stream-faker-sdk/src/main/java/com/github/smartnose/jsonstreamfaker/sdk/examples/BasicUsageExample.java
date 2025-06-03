package com.github.smartnose.jsonstreamfaker.sdk.examples;

import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClient;
import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClientFactory;
import com.github.smartnose.jsonstreamfaker.sdk.exception.JsonStreamFakerException;
import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.Schema;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;

import java.util.List;

/**
 * Example demonstrating basic usage of the JSON Stream Faker SDK
 */
public class BasicUsageExample {

    public static void main(String[] args) {
        // Create client with default configuration (localhost:8080)
        JsonStreamFakerClient client = JsonStreamFakerClientFactory.createDefault();
        
        try {
            // Example 1: List all existing schemas
            System.out.println("=== Listing all schemas ===");
            List<Schema> schemas = client.getAllSchemas();
            if (schemas.isEmpty()) {
                System.out.println("No schemas found.");
            } else {
                schemas.forEach(schema -> 
                    System.out.printf("Schema: %s (ID: %s, Topic: %s, Active: %s)%n", 
                        schema.getSchemaName(), schema.getId(), schema.getKafkaTopic(), schema.isActive()));
            }
            
            // Example 2: Create a new schema
            System.out.println("\n=== Creating a new schema ===");
            String sampleSchema = """
                {
                  "type": "object",
                  "properties": {
                    "userId": {
                      "type": "string",
                      "faker": "uuid"
                    },
                    "userName": {
                      "type": "string",
                      "faker": "name.fullName"
                    },
                    "email": {
                      "type": "string",
                      "faker": "internet.emailAddress"
                    },
                    "action": {
                      "type": "string",
                      "enum": ["login", "logout", "purchase", "view_product", "add_to_cart"]
                    },
                    "sessionId": {
                      "type": "string",
                      "faker": "random.alphaNumeric(16)"
                    }
                  },
                  "required": ["userId", "userName", "email", "action", "sessionId"]
                }
                """;
            
            CreateSchemaRequest request = CreateSchemaRequest.builder()
                    .schemaName("user-activity-events")
                    .kafkaTopic("user-events")
                    .schemaContent(sampleSchema)
                    .batchSize(5)
                    .intervalMs(2000)
                    .autoStart(false)
                    .addGenerationTimestamp(true)
                    .timestampFieldName("eventTime")
                    .build();
            
            SchemaDetail newSchema = client.createSchema(request);
            System.out.printf("Created schema: %s (ID: %s)%n", 
                newSchema.getSchemaName(), newSchema.getId());
            
            // Example 3: Get the detailed schema information
            System.out.println("\n=== Getting schema details ===");
            SchemaDetail detail = client.getSchema(newSchema.getId());
            System.out.printf("Schema Name: %s%n", detail.getSchemaName());
            System.out.printf("Kafka Topic: %s%n", detail.getKafkaTopic());
            System.out.printf("Batch Size: %d%n", detail.getBatchSize());
            System.out.printf("Interval: %d ms%n", detail.getIntervalMs());
            System.out.printf("Add Timestamp: %s%n", detail.isAddGenerationTimestamp());
            System.out.printf("Timestamp Field: %s%n", detail.getTimestampFieldName());
            
            // Example 4: Start the schema generator
            System.out.println("\n=== Starting schema generator ===");
            var startResponse = client.startSchema(newSchema.getId());
            System.out.printf("Start result: %s (Success: %s)%n", 
                startResponse.getMessage(), startResponse.isSuccess());
            
            // Wait a bit to let it generate some data
            System.out.println("Letting it run for 10 seconds...");
            Thread.sleep(10000);
            
            // Example 5: Check the schema status and message count
            System.out.println("\n=== Checking schema status ===");
            SchemaDetail updatedDetail = client.getSchema(newSchema.getId());
            System.out.printf("Schema is active: %s%n", updatedDetail.isActive());
            System.out.printf("Messages generated: %d%n", updatedDetail.getMessageCount());
            
            // Example 6: Pause the generator
            System.out.println("\n=== Pausing schema generator ===");
            var pauseResponse = client.pauseSchema(newSchema.getId());
            System.out.printf("Pause result: %s (Success: %s)%n", 
                pauseResponse.getMessage(), pauseResponse.isSuccess());
            
            // Example 7: Resume the generator
            System.out.println("\n=== Resuming schema generator ===");
            var resumeResponse = client.startSchema(newSchema.getId());
            System.out.printf("Resume result: %s (Success: %s)%n", 
                resumeResponse.getMessage(), resumeResponse.isSuccess());
            
            // Let it run a bit more
            Thread.sleep(5000);
            
            // Example 8: Stop the generator
            System.out.println("\n=== Stopping schema generator ===");
            var stopResponse = client.stopSchema(newSchema.getId());
            System.out.printf("Stop result: %s (Success: %s)%n", 
                stopResponse.getMessage(), stopResponse.isSuccess());
            
            // Example 9: Get final statistics
            System.out.println("\n=== Final statistics ===");
            SchemaDetail finalDetail = client.getSchema(newSchema.getId());
            System.out.printf("Final message count: %d%n", finalDetail.getMessageCount());
            System.out.printf("Schema is active: %s%n", finalDetail.isActive());
            System.out.printf("Schema is paused: %s%n", finalDetail.isPaused());
            
            // Example 10: Clean up - delete the schema
            System.out.println("\n=== Cleaning up ===");
            var deleteResponse = client.deleteSchema(newSchema.getId());
            System.out.printf("Delete result: %s (Success: %s)%n", 
                deleteResponse.getMessage(), deleteResponse.isSuccess());
            
        } catch (JsonStreamFakerException e) {
            System.err.printf("API Error: %s", e.getMessage());
            if (e.hasStatusCode()) {
                System.err.printf(" (HTTP %d)", e.getStatusCode());
            }
            System.err.println();
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.err.println("Thread interrupted");
            Thread.currentThread().interrupt();
        } finally {
            // Always close the client to release resources
            client.close();
            System.out.println("\nClient closed. Example completed.");
        }
    }
}
