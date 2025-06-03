package com.github.smartnose.jsonstreamfaker.sdk.examples;

import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClient;
import com.github.smartnose.jsonstreamfaker.sdk.JsonStreamFakerClientFactory;
import com.github.smartnose.jsonstreamfaker.sdk.exception.JsonStreamFakerException;
import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;
import com.github.smartnose.jsonstreamfaker.sdk.util.SchemaTemplates;

/**
 * Example demonstrating how to use predefined schema templates
 */
public class SchemaTemplatesExample {

    public static void main(String[] args) {
        JsonStreamFakerClient client = JsonStreamFakerClientFactory.createDefault();
        
        try {
            System.out.println("=== Schema Templates Example ===\n");
            
            // Example 1: Create an e-commerce order schema
            System.out.println("1. Creating e-commerce order schema...");
            SchemaDetail orderSchema = createSchemaFromTemplate(
                client,
                "ecommerce-orders",
                "orders-topic",
                SchemaTemplates.ECOMMERCE_ORDER_SCHEMA,
                10,  // 10 messages per batch
                2000 // every 2 seconds
            );
            System.out.printf("   ✓ Created: %s (ID: %s)%n", orderSchema.getSchemaName(), orderSchema.getId());
            
            // Example 2: Create an IoT sensor schema
            System.out.println("\n2. Creating IoT sensor data schema...");
            SchemaDetail iotSchema = createSchemaFromTemplate(
                client,
                "iot-sensors",
                "sensor-data-topic",
                SchemaTemplates.IOT_SENSOR_SCHEMA,
                20,  // 20 messages per batch
                1000 // every 1 second
            );
            System.out.printf("   ✓ Created: %s (ID: %s)%n", iotSchema.getSchemaName(), iotSchema.getId());
            
            // Example 3: Create a web analytics schema
            System.out.println("\n3. Creating web analytics schema...");
            SchemaDetail analyticsSchema = createSchemaFromTemplate(
                client,
                "web-analytics",
                "analytics-topic",
                SchemaTemplates.WEB_ANALYTICS_SCHEMA,
                15,  // 15 messages per batch
                1500 // every 1.5 seconds
            );
            System.out.printf("   ✓ Created: %s (ID: %s)%n", analyticsSchema.getSchemaName(), analyticsSchema.getId());
            
            // Example 4: Create a financial transaction schema
            System.out.println("\n4. Creating financial transaction schema...");
            SchemaDetail financeSchema = createSchemaFromTemplate(
                client,
                "financial-transactions",
                "transactions-topic",
                SchemaTemplates.FINANCIAL_TRANSACTION_SCHEMA,
                5,   // 5 messages per batch
                3000 // every 3 seconds
            );
            System.out.printf("   ✓ Created: %s (ID: %s)%n", financeSchema.getSchemaName(), financeSchema.getId());
            
            // Example 5: Create a user profile schema
            System.out.println("\n5. Creating user profile schema...");
            SchemaDetail userSchema = createSchemaFromTemplate(
                client,
                "user-profiles",
                "users-topic",
                SchemaTemplates.USER_PROFILE_SCHEMA,
                8,   // 8 messages per batch
                2500 // every 2.5 seconds
            );
            System.out.printf("   ✓ Created: %s (ID: %s)%n", userSchema.getSchemaName(), userSchema.getId());
            
            System.out.println("\n=== All schemas created successfully! ===");
            
            // Start all schemas
            System.out.println("\n=== Starting all generators ===");
            startSchema(client, orderSchema, "E-commerce orders");
            startSchema(client, iotSchema, "IoT sensors");
            startSchema(client, analyticsSchema, "Web analytics");
            startSchema(client, financeSchema, "Financial transactions");
            startSchema(client, userSchema, "User profiles");
            
            // Let them run for a while
            System.out.println("\n⏳ Letting generators run for 30 seconds...");
            Thread.sleep(30000);
            
            // Show statistics
            System.out.println("\n=== Generation Statistics ===");
            showSchemaStats(client, orderSchema);
            showSchemaStats(client, iotSchema);
            showSchemaStats(client, analyticsSchema);
            showSchemaStats(client, financeSchema);
            showSchemaStats(client, userSchema);
            
            // Stop all schemas
            System.out.println("\n=== Stopping all generators ===");
            stopSchema(client, orderSchema, "E-commerce orders");
            stopSchema(client, iotSchema, "IoT sensors");
            stopSchema(client, analyticsSchema, "Web analytics");
            stopSchema(client, financeSchema, "Financial transactions");
            stopSchema(client, userSchema, "User profiles");
            
            // Optionally clean up (uncomment to delete schemas)
            /*
            System.out.println("\n=== Cleaning up ===");
            deleteSchema(client, orderSchema, "E-commerce orders");
            deleteSchema(client, iotSchema, "IoT sensors");
            deleteSchema(client, analyticsSchema, "Web analytics");
            deleteSchema(client, financeSchema, "Financial transactions");
            deleteSchema(client, userSchema, "User profiles");
            */
            
            System.out.println("\n✅ Example completed successfully!");
            
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            client.close();
        }
    }
    
    private static SchemaDetail createSchemaFromTemplate(
            JsonStreamFakerClient client,
            String schemaName,
            String kafkaTopic,
            String schemaContent,
            int batchSize,
            int intervalMs) throws JsonStreamFakerException {
        
        CreateSchemaRequest request = CreateSchemaRequest.builder()
                .schemaName(schemaName)
                .kafkaTopic(kafkaTopic)
                .schemaContent(schemaContent)
                .batchSize(batchSize)
                .intervalMs(intervalMs)
                .autoStart(false)
                .addGenerationTimestamp(true)
                .timestampFieldName("timestamp")
                .build();
        
        return client.createSchema(request);
    }
    
    private static void startSchema(JsonStreamFakerClient client, SchemaDetail schema, String displayName) {
        try {
            var response = client.startSchema(schema.getId());
            if (response.isSuccess()) {
                System.out.printf("   ✓ Started: %s%n", displayName);
            } else {
                System.out.printf("   ❌ Failed to start: %s - %s%n", displayName, response.getMessage());
            }
        } catch (JsonStreamFakerException e) {
            System.out.printf("   ❌ Error starting %s: %s%n", displayName, e.getMessage());
        }
    }
    
    private static void stopSchema(JsonStreamFakerClient client, SchemaDetail schema, String displayName) {
        try {
            var response = client.stopSchema(schema.getId());
            if (response.isSuccess()) {
                System.out.printf("   ✓ Stopped: %s%n", displayName);
            } else {
                System.out.printf("   ❌ Failed to stop: %s - %s%n", displayName, response.getMessage());
            }
        } catch (JsonStreamFakerException e) {
            System.out.printf("   ❌ Error stopping %s: %s%n", displayName, e.getMessage());
        }
    }
    
    private static void deleteSchema(JsonStreamFakerClient client, SchemaDetail schema, String displayName) {
        try {
            var response = client.deleteSchema(schema.getId());
            if (response.isSuccess()) {
                System.out.printf("   ✓ Deleted: %s%n", displayName);
            } else {
                System.out.printf("   ❌ Failed to delete: %s - %s%n", displayName, response.getMessage());
            }
        } catch (JsonStreamFakerException e) {
            System.out.printf("   ❌ Error deleting %s: %s%n", displayName, e.getMessage());
        }
    }
    
    private static void showSchemaStats(JsonStreamFakerClient client, SchemaDetail schema) {
        try {
            SchemaDetail updated = client.getSchema(schema.getId());
            System.out.printf("   📊 %-25s: %,8d messages | Active: %-5s | Paused: %-5s%n",
                updated.getSchemaName(),
                updated.getMessageCount(),
                updated.isActive(),
                updated.isPaused());
        } catch (JsonStreamFakerException e) {
            System.out.printf("   ❌ Error getting stats for %s: %s%n", schema.getSchemaName(), e.getMessage());
        }
    }
}
