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
    private final SchemaValidationService schemaValidationService;
    private final SchemaMetadataService schemaMetadataService;
    
    @Autowired
    public SchemaController(SchemaManager schemaManager, JsonStreamFakerConfig config,
                            SchemaValidationService schemaValidationService,
                            SchemaMetadataService schemaMetadataService) {
        this.schemaManager = schemaManager;
        this.config = config;
        this.schemaValidationService = schemaValidationService;
        this.schemaMetadataService = schemaMetadataService;
    }
    
    /**
     * Stream schema updates using Server-Sent Events (SSE)
     * This endpoint allows clients to receive real-time updates about schema message counts
     */
    // Shared executor service for SSE tasks to avoid creating a new thread for each client
    private static final ExecutorService sseExecutor = Executors.newCachedThreadPool();
    
    /**
     * Stream schema updates using Server-Sent Events (SSE)
     * Enhanced implementation with better heartbeat, timeouts and connection handling
     */
    @GetMapping(path = "/stream-updates", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamSchemaUpdates() {
        // Set a longer timeout to prevent premature disconnection (5 minutes)
        SseEmitter emitter = new SseEmitter(300000L); // 5 minutes timeout
        
        // Create a task that emits schema updates periodically
        Runnable sseTask = () -> {
            try {
                int updateCount = 0;
                boolean initialEventSent = false;
                long lastSuccessTime = System.currentTimeMillis();
                long lastDataTime = System.currentTimeMillis();
                
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        long currentTime = System.currentTimeMillis();
                        boolean sendHeartbeat = (currentTime - lastSuccessTime) > 5000; // 5 seconds between heartbeats
                        boolean sendData = (currentTime - lastDataTime) > 1000; // 1 second between data updates
                        
                        if (!initialEventSent) {
                            // For first event, establish connection with proper headers
                            emitter.send(SseEmitter.event()
                                .comment("Connection initializing")
                                .build());
                            Thread.sleep(100);
                            
                            // Send initial data immediately
                            Collection<SchemaConfig> initialConfigs = schemaManager.getAllSchemaConfigs();
                            List<SchemaDto> initialDtos = initialConfigs.stream()
                                    .map(this::convertToSchemaDto)
                                    .collect(Collectors.toList());
                            
                            emitter.send(SseEmitter.event()
                                    .name("schema-updates")
                                    .id("init")
                                    .data(initialDtos)
                                    .reconnectTime(3000)
                                    .build());
                            
                            emitter.send(SseEmitter.event()
                                .comment("Connection established")
                                .build());
                                
                            initialEventSent = true;
                            lastSuccessTime = currentTime;
                            lastDataTime = currentTime;
                            
                            // Log connection establishment
                            System.out.println("SSE connection established with client");
                        } else if (sendHeartbeat) {
                            // Send a periodic heartbeat with timestamp to keep connection alive
                            String timestamp = String.valueOf(System.currentTimeMillis());
                            emitter.send(SseEmitter.event()
                                .comment("heartbeat-" + timestamp)
                                .build());
                                
                            lastSuccessTime = currentTime;
                            
                            // Only log occasional heartbeats to avoid console spam
                            if (updateCount % 12 == 0) { // Log every minute approx (12 * 5sec)
                                System.out.println("Sent SSE heartbeat ping #" + (updateCount/12));
                            }
                        }
                        
                        // Send actual data updates at a different frequency than heartbeats
                        if (sendData) {
                            Collection<SchemaConfig> schemaConfigs = schemaManager.getAllSchemaConfigs();
                            List<SchemaDto> dtos = schemaConfigs.stream()
                                    .map(this::convertToSchemaDto)
                                    .collect(Collectors.toList());
                            
                            // Send update to client with a unique ID and timestamp
                            emitter.send(SseEmitter.event()
                                    .name("schema-updates")
                                    .id(String.valueOf(updateCount) + "-" + System.currentTimeMillis())
                                    .data(dtos)
                                    .reconnectTime(3000) // Suggest reconnect time if connection lost
                                    .build());
                            
                            lastDataTime = currentTime;
                            
                            // Log every 30 updates (approximately 30 seconds)
                            if (++updateCount % 30 == 0) {
                                System.out.println("Sent SSE data update #" + updateCount);
                            }
                        }
                    } catch (Exception e) {
                        // If client is disconnected, stop the loop
                        if (e instanceof IllegalStateException && e.getMessage() != null && 
                            (e.getMessage().contains("AsyncRequestTimeoutException") || 
                             e.getMessage().contains("connection"))) {
                            System.out.println("Client disconnected, stopping SSE updates: " + e.getMessage());
                            break;
                        } else {
                            System.out.println("Error sending SSE event: " + e.getMessage() + 
                                               " (will retry in 2s)");
                            // Longer pause before next attempt to avoid rapid retries
                            Thread.sleep(2000);
                        }
                    }
                    
                    // Brief pause between checks - shorter interval for more responsive system
                    Thread.sleep(200);
                }
            } catch (InterruptedException e) {
                // Thread was interrupted, complete the emitter
                System.out.println("SSE task interrupted");
            } catch (Exception e) {
                System.err.println("Unexpected SSE error: " + e.getMessage());
                emitter.completeWithError(e);
            } finally {
                // Ensure we complete the emitter if the thread ends for any reason
                try {
                    emitter.complete();
                } catch (Exception ex) {
                    // Ignore errors during completion
                }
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
            System.out.println("SSE connection timed out after " + (300000L/60000) + " minutes of inactivity");
            future.cancel(true); // Interrupt the thread to stop sending updates
            emitter.complete();
        });
        
        emitter.onError(e -> {
            System.out.println("SSE connection error: " + e.getMessage());
            // Add debug info
            e.printStackTrace();
            future.cancel(true); // Interrupt the thread to stop sending updates
        });
        
        // Send an initial comment to establish the connection immediately
        try {
            emitter.send(SseEmitter.event()
                .comment("Connection initializing - server time: " + System.currentTimeMillis())
                .build());
        } catch (Exception e) {
            System.err.println("Error sending initial SSE event: " + e.getMessage());
        }
        
        return emitter;
    }
    
    /**
     * Validate a schema without registering it
     */
    @PostMapping("/validate")
    public ResponseEntity<SchemaValidationResponse> validateSchema(@RequestBody SchemaValidationRequest request) {
        if (request.getSchemaContent() == null || request.getSchemaContent().isBlank()) {
            SchemaValidationResponse response = new SchemaValidationResponse(
                    false,
                    List.of("schemaContent is required"),
                    null
            );
            return ResponseEntity.badRequest().body(response);
        }

        SchemaValidationResult result = schemaValidationService.validate(request.getSchemaContent());
        Map<String, Object> summary = result.isValid() ? buildSchemaSummary(result.getSchema()) : null;
        SchemaValidationResponse response = new SchemaValidationResponse(result.isValid(), result.getErrors(), summary);
        return ResponseEntity.ok(response);
    }

    /**
     * Return metadata describing supported schema features and semantic tags
     */
    @GetMapping("/metadata")
    public ResponseEntity<SchemaMetadataResponse> getMetadata() {
        return ResponseEntity.ok(schemaMetadataService.getMetadata());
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
            
            // Get the created schema configuration and return it as SchemaDetailDto
            SchemaConfig config = schemaManager.getSchemaConfig(schemaId);
            if (config == null) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ApiResponseDto("Error retrieving created schema", false));
            }
            
            SchemaDetailDto schemaDetail = convertToSchemaDetailDto(config);
            
            return ResponseEntity.status(HttpStatus.CREATED).body(schemaDetail);
            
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

    private Map<String, Object> buildSchemaSummary(JsonSchema schema) {
        Map<String, Object> summary = new HashMap<>();
        summary.put("rootType", schema.getRootType());
        summary.put("topLevelFieldCount", schema.getFields() != null ? schema.getFields().size() : 0);
        summary.put("topLevelFields", schema.getFields() != null ? new ArrayList<>(schema.getFields().keySet()) : List.of());
        return summary;
    }
}
