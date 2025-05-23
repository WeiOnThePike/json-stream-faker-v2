package com.github.smartnose.jsonstreamfaker;

import com.github.smartnose.jsonstreamfaker.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * REST controller for managing JSON schemas and data generation
 */
@RestController
@RequestMapping("/api/schemas")
@CrossOrigin(origins = "*") // Enable CORS for the frontend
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