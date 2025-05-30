package com.github.smartnose.jsonstreamfaker;

import com.github.smartnose.jsonstreamfaker.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * REST controller for managing JSON schemas and data generation
 */
@RestController
@RequestMapping("/api/schemas")
@CrossOrigin(origins = "*", allowedHeaders = "*", exposedHeaders = "Content-Type", allowCredentials = "false") // Enhanced CORS settings
public class SchemaController {
    
    private final SchemaManager schemaManager;
    private final JsonStreamFakerConfig config;
    
    @Autowired
    public SchemaController(SchemaManager schemaManager, JsonStreamFakerConfig config) {
        this.schemaManager = schemaManager;
        this.config = config;
    }
    
    /**
     * Stream schema updates using Server-Sent Events (SSE)
     * This endpoint allows clients to receive real-time updates about schema message counts
     */
    // Shared executor service for SSE tasks to avoid creating a new thread for each client
    private static final ExecutorService sseExecutor = Executors.newCachedThreadPool();
    
    @GetMapping(path = "/stream-updates", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamSchemaUpdates() {
        // Set a longer timeout to prevent premature disconnection (10 minutes)
        SseEmitter emitter = new SseEmitter(600000L); // 10 minutes timeout
        
        // Create a task that emits schema updates periodically
        Runnable sseTask = () -> {
            try {
                int updateCount = 0;
                boolean initialEventSent = false;
                long lastSuccessTime = System.currentTimeMillis();
                
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        // Send a heartbeat comment regularly to keep connection alive
                        long currentTime = System.currentTimeMillis();
                        boolean sendHeartbeat = (currentTime - lastSuccessTime) > 15000; // 15 seconds
                        
                        if (!initialEventSent) {
                            // For first event, send multiple comments to establish connection reliably
                            emitter.send(SseEmitter.event().comment("Connection initializing").build());
                            Thread.sleep(50);
                            emitter.send(SseEmitter.event().comment("Connection established").build());
                            initialEventSent = true;
                            // Small delay to ensure connection is properly established
                            Thread.sleep(100);
                        } else if (sendHeartbeat) {
                            // Send a periodic heartbeat to keep the connection alive
                            emitter.send(SseEmitter.event().comment("Heartbeat " + updateCount).build());
                            lastSuccessTime = currentTime;
                            System.out.println("Sent SSE heartbeat #" + updateCount);
                            Thread.sleep(100); // Brief pause after heartbeat
                        }
                        
                        // Get all schema configs and convert to DTOs
                        Collection<SchemaConfig> schemaConfigs = schemaManager.getAllSchemaConfigs();
                        List<SchemaDto> dtos = schemaConfigs.stream()
                                .map(this::convertToSchemaDto)
                                .collect(Collectors.toList());
                        
                        // Send update to client with a unique ID
                        emitter.send(SseEmitter.event()
                                .name("schema-updates")
                                .id(String.valueOf(updateCount))
                                .data(dtos)
                                .reconnectTime(3000) // Suggest reconnect time if connection lost
                        );
                        
                        // Update the last successful send time
                        lastSuccessTime = System.currentTimeMillis();
                        
                        // Log every 5 updates
                        if (++updateCount % 5 == 0) {
                            System.out.println("Sent SSE data update #" + updateCount);
                        }
                    } catch (Exception e) {
                        // If client is disconnected, stop the loop
                        if (e instanceof IllegalStateException) {
                            System.out.println("Client disconnected, stopping SSE updates: " + e.getMessage());
                            break;
                        } else {
                            System.out.println("Error sending SSE event: " + e.getMessage());
                            // Short pause before next attempt
                            Thread.sleep(1000);
                        }
                    }
                    
                    // Wait before sending next update - shorter interval for more responsive updates
                    Thread.sleep(300);
                }
            } catch (InterruptedException e) {
                // Thread was interrupted, complete the emitter
                System.out.println("SSE task interrupted");
            } catch (Exception e) {
                System.err.println("Unexpected SSE error: " + e.getMessage());
                emitter.completeWithError(e);
            }
        };
        
        // Submit the task to the executor
        Future<?> future = sseExecutor.submit(sseTask);
        
        // Handle client disconnect to clean up resources with better logging
        emitter.onCompletion(() -> {
            System.out.println("SSE connection completed gracefully");
            future.cancel(true); // Interrupt the thread to stop sending updates
        });
        
        emitter.onTimeout(() -> {
            System.out.println("SSE connection timed out after inactivity");
            future.cancel(true); // Interrupt the thread to stop sending updates
            emitter.complete();
        });
        
        emitter.onError(e -> {
            System.out.println("SSE connection error: " + e.getMessage());
            future.cancel(true); // Interrupt the thread to stop sending updates
            // Don't call complete with error as it can prevent reconnection
        });
        
        // Send an initial comment to establish the connection immediately
        try {
            // This helps the browser establish the connection immediately
            emitter.send(SseEmitter.event()
                .comment("Connection initializing")
                .build());
        } catch (Exception e) {
            System.err.println("Error sending initial SSE event: " + e.getMessage());
        }
        
        return emitter;
    }
    
    /**
     * Get all schemas
     */
    @GetMapping
    public ResponseEntity<List<SchemaDto>> getAllSchemas() {
        Collection<SchemaConfig> schemaConfigs = schemaManager.getAllSchemaConfigs();
        List<SchemaDto> dtos = schemaConfigs.stream()
                .map(this::convertToSchemaDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    /**
     * Get a specific schema by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<SchemaDetailDto> getSchema(@PathVariable String id) {
        SchemaConfig config = schemaManager.getSchemaConfig(id);
        if (config == null) {
            return ResponseEntity.notFound().build();
        }
        
        SchemaDetailDto dto = convertToSchemaDetailDto(config);
        return ResponseEntity.ok(dto);
    }
    
    /**
     * Add a new schema
     */
    @PostMapping
    public ResponseEntity<?> addSchema(@RequestBody CreateSchemaDto createDto) {
        try {
            // Extract parameters
            String schemaContent = createDto.getSchemaContent();
            String schemaName = createDto.getSchemaName();
            String kafkaTopic = createDto.getKafkaTopic();
            Integer batchSize = createDto.getBatchSize();
            Integer intervalMs = createDto.getIntervalMs();
            
            // Validate required parameters
            if (schemaContent == null || schemaName == null || kafkaTopic == null) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponseDto("Missing required parameters. Required: schemaContent, schemaName, kafkaTopic", false));
            }
            
            // Add schema with datetime options
            String schemaId = schemaManager.addSchema(
                    schemaContent, schemaName, kafkaTopic, batchSize, intervalMs,
                    createDto.isAddGenerationTimestamp(), createDto.getTimestampFieldName());
            
            // Start generator if requested
            if (createDto.isAutoStart()) {
                schemaManager.startGenerator(schemaId);
            }
            
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("id", schemaId, "message", "Schema added successfully"));
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponseDto("Error adding schema: " + e.getMessage(), false));
        }
    }
    
    /**
     * Update Kafka properties
     */
    @PostMapping("/kafka-properties")
    public ResponseEntity<ApiResponseDto> updateKafkaProperties(@RequestBody Map<String, String> properties) {
        try {
            Properties kafkaProps = new Properties();
            kafkaProps.putAll(properties);
            schemaManager.setKafkaProperties(kafkaProps);
            return ResponseEntity.ok(new ApiResponseDto("Kafka properties updated successfully", true));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponseDto("Error updating Kafka properties: " + e.getMessage(), false));
        }
    }
    
    /**
     * Start a generator
     */
    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponseDto> startGenerator(@PathVariable String id) {
        boolean success = schemaManager.startGenerator(id);
        if (success) {
            return ResponseEntity.ok(new ApiResponseDto("Generator started successfully", true));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponseDto("Schema not found or could not be started", false));
        }
    }
    
    /**
     * Pause a generator
     */
    @PostMapping("/{id}/pause")
    public ResponseEntity<ApiResponseDto> pauseGenerator(@PathVariable String id) {
        boolean success = schemaManager.pauseGenerator(id);
        if (success) {
            return ResponseEntity.ok(new ApiResponseDto("Generator paused successfully", true));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponseDto("Schema not found or could not be paused", false));
        }
    }
    
    /**
     * Stop a generator
     */
    @PostMapping("/{id}/stop")
    public ResponseEntity<ApiResponseDto> stopGenerator(@PathVariable String id) {
        boolean success = schemaManager.stopGenerator(id);
        if (success) {
            return ResponseEntity.ok(new ApiResponseDto("Generator stopped successfully", true));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponseDto("Schema not found or could not be stopped", false));
        }
    }
    
    /**
     * Delete a schema
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponseDto> deleteSchema(@PathVariable String id) {
        boolean success = schemaManager.removeSchema(id);
        if (success) {
            return ResponseEntity.ok(new ApiResponseDto("Schema removed successfully", true));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponseDto("Schema not found or could not be removed", false));
        }
    }
    
    /**
     * Get status of all generators
     */
    @GetMapping("/status")
    public ResponseEntity<List<SchemaDto>> getStatus() {
        Collection<SchemaConfig> schemaConfigs = schemaManager.getAllSchemaConfigs();
        List<SchemaDto> dtos = schemaConfigs.stream()
                .map(this::convertToSchemaDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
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
    
    /**
     * Convert SchemaConfig to SchemaDto
     */
    private SchemaDto convertToSchemaDto(SchemaConfig config) {
        return new SchemaDto(
            config.getId(),
            config.getSchemaName(),
            config.getKafkaTopic(),
            config.isActive(),
            config.isPaused(),
            config.getMessageCount(),
            config.getBatchSize(),
            config.getIntervalMs()
        );
    }
    
    /**
     * Convert SchemaConfig to SchemaDetailDto
     */
    private SchemaDetailDto convertToSchemaDetailDto(SchemaConfig config) {
        return new SchemaDetailDto(
            config.getId(),
            config.getSchemaName(),
            config.getKafkaTopic(),
            config.isActive(),
            config.isPaused(),
            config.getMessageCount(),
            config.getBatchSize(),
            config.getIntervalMs(),
            config.getSchemaContent(),
            config.isAddGenerationTimestamp(),
            config.getTimestampFieldName()
        );
    }
}