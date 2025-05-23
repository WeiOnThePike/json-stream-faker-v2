package com.github.smartnose.jsonstreamfaker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Map;
import java.util.Properties;

/**
 * REST controller for managing JSON schemas and data generation
 */
@RestController
@RequestMapping("/api/schemas")
public class SchemaController {
    
    private final SchemaManager schemaManager;
    private final JsonStreamFakerConfig config;
    
    @Autowired
    public SchemaController(SchemaManager schemaManager, JsonStreamFakerConfig config) {
        this.schemaManager = schemaManager;
        this.config = config;
    }
    
    /**
     * Get all schemas
     */
    @GetMapping
    public ResponseEntity<Collection<SchemaConfig>> getAllSchemas() {
        return ResponseEntity.ok(schemaManager.getAllSchemaConfigs());
    }
    
    /**
     * Get a specific schema by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<SchemaConfig> getSchema(@PathVariable String id) {
        SchemaConfig config = schemaManager.getSchemaConfig(id);
        if (config == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(config);
    }
    
    /**
     * Add a new schema
     */
    @PostMapping
    public ResponseEntity<?> addSchema(@RequestBody Map<String, Object> request) {
        try {
            // Extract parameters
            String schemaContent = (String) request.get("schemaContent");
            String schemaName = (String) request.get("schemaName");
            String kafkaTopic = (String) request.get("kafkaTopic");
            
            Integer batchSize = null;
            if (request.containsKey("batchSize")) {
                batchSize = (Integer) request.get("batchSize");
            }
            
            Integer intervalMs = null;
            if (request.containsKey("intervalMs")) {
                intervalMs = (Integer) request.get("intervalMs");
            }
            
            // Validate required parameters
            if (schemaContent == null || schemaName == null || kafkaTopic == null) {
                return ResponseEntity.badRequest()
                        .body("Missing required parameters. Required: schemaContent, schemaName, kafkaTopic");
            }
            
            // Extract datetime-related parameters
            boolean addGenerationTimestamp = Boolean.parseBoolean(
                    request.getOrDefault("addGenerationTimestamp", "false").toString());
            
            String timestampFieldName = null;
            if (request.containsKey("timestampFieldName")) {
                timestampFieldName = (String) request.get("timestampFieldName");
            }
            
            // Add schema with datetime options
            String schemaId = schemaManager.addSchema(
                    schemaContent, schemaName, kafkaTopic, batchSize, intervalMs,
                    addGenerationTimestamp, timestampFieldName);
            
            // Start generator if requested
            Boolean autoStart = (Boolean) request.getOrDefault("autoStart", false);
            if (autoStart) {
                schemaManager.startGenerator(schemaId);
            }
            
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("id", schemaId, "message", "Schema added successfully"));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error adding schema: " + e.getMessage());
        }
    }
    
    /**
     * Update Kafka properties
     */
    @PostMapping("/kafka-properties")
    public ResponseEntity<String> updateKafkaProperties(@RequestBody Map<String, String> properties) {
        try {
            Properties kafkaProps = new Properties();
            kafkaProps.putAll(properties);
            schemaManager.setKafkaProperties(kafkaProps);
            return ResponseEntity.ok("Kafka properties updated successfully");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error updating Kafka properties: " + e.getMessage());
        }
    }
    
    /**
     * Start a generator
     */
    @PostMapping("/{id}/start")
    public ResponseEntity<String> startGenerator(@PathVariable String id) {
        boolean success = schemaManager.startGenerator(id);
        if (success) {
            return ResponseEntity.ok("Generator started successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Schema not found or could not be started");
        }
    }
    
    /**
     * Pause a generator
     */
    @PostMapping("/{id}/pause")
    public ResponseEntity<String> pauseGenerator(@PathVariable String id) {
        boolean success = schemaManager.pauseGenerator(id);
        if (success) {
            return ResponseEntity.ok("Generator paused successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Schema not found or could not be paused");
        }
    }
    
    /**
     * Stop a generator
     */
    @PostMapping("/{id}/stop")
    public ResponseEntity<String> stopGenerator(@PathVariable String id) {
        boolean success = schemaManager.stopGenerator(id);
        if (success) {
            return ResponseEntity.ok("Generator stopped successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Schema not found or could not be stopped");
        }
    }
    
    /**
     * Delete a schema
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteSchema(@PathVariable String id) {
        boolean success = schemaManager.removeSchema(id);
        if (success) {
            return ResponseEntity.ok("Schema removed successfully");
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Schema not found or could not be removed");
        }
    }
    
    /**
     * Get status of all generators
     */
    @GetMapping("/status")
    public ResponseEntity<Collection<SchemaConfig>> getStatus() {
        return ResponseEntity.ok(schemaManager.getAllSchemaConfigs());
    }
    
    /**
     * Get application configuration
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        Map<String, Object> configMap = Map.of(
            "kafka", Map.of(
                "defaultBootstrapServers", config.getKafka().getDefaultBootstrapServers(),
                "autoCreateTopics", config.getKafka().isAutoCreateTopics()
            ),
            "defaults", Map.of(
                "batchSize", config.getDefaults().getBatchSize(),
                "intervalMs", config.getDefaults().getIntervalMs()
            )
        );
        return ResponseEntity.ok(configMap);
    }
}