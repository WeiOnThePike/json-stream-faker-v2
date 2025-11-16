package com.github.smartnose.jsonstreamfaker;

import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manages multiple schemas and their associated generators and sinks
 */
@Service
public class SchemaManager {
    private static final Logger logger = LoggerFactory.getLogger(SchemaManager.class);
    
    private final Map<String, SchemaConfig> schemaConfigs = new HashMap<>();
    private final Map<String, FakeDataGenerator> generators = new HashMap<>();
    private final Map<String, KafkaDataSink> sinks = new HashMap<>();
    private final Map<String, Thread> generatorThreads = new HashMap<>();
    private final Properties kafkaProperties;
    private final ExecutorService executorService;
    private final JsonStreamFakerConfig config;
    private final SchemaValidationService schemaValidationService;
    
    @Autowired
    public SchemaManager(JsonStreamFakerConfig config, SchemaValidationService schemaValidationService) {
        this.config = config;
        this.schemaValidationService = schemaValidationService;
        
        // Initialize Kafka properties from configuration
        this.kafkaProperties = new Properties();
        this.kafkaProperties.put("bootstrap.servers", config.getKafka().getDefaultBootstrapServers());
        
        this.executorService = Executors.newCachedThreadPool();
        
        logger.info("SchemaManager initialized with Kafka bootstrap servers: {}", 
                config.getKafka().getDefaultBootstrapServers());
    }
    
    /**
     * Updates Kafka properties
     *
     * @param properties New Kafka properties
     */
    public void setKafkaProperties(Properties properties) {
        synchronized (kafkaProperties) {
            kafkaProperties.clear();
            kafkaProperties.putAll(properties);
            
            // Make sure bootstrap.servers is set
            if (!kafkaProperties.containsKey("bootstrap.servers")) {
                kafkaProperties.put("bootstrap.servers", config.getKafka().getDefaultBootstrapServers());
            }
        }
    }
    
    /**
     * Adds a new schema configuration
     *
     * @param schemaContent JSON schema content
     * @param schemaName Name of the schema
     * @param kafkaTopic Kafka topic to send data to
     * @param batchSize Batch size for Kafka messages (or null to use default)
     * @param intervalMs Interval between batches in milliseconds (or null to use default)
     * @return The ID of the newly added schema
     * @throws Exception If there was an error parsing the schema
     */
    public String addSchema(String schemaContent, String schemaName, String kafkaTopic, 
                           Integer batchSize, Integer intervalMs) throws Exception {
        return addSchema(schemaContent, schemaName, kafkaTopic, batchSize, intervalMs, false, null);
    }
    
    /**
     * Adds a new schema configuration with timestamp options
     *
     * @param schemaContent JSON schema content
     * @param schemaName Name of the schema
     * @param kafkaTopic Kafka topic to send data to
     * @param batchSize Batch size for Kafka messages (or null to use default)
     * @param intervalMs Interval between batches in milliseconds (or null to use default)
     * @param addGenerationTimestamp Whether to add a generation timestamp to each message
     * @param timestampFieldName Name of the timestamp field (defaults to "_generatedAt")
     * @return The ID of the newly added schema
     * @throws Exception If there was an error parsing the schema
     */
    public String addSchema(String schemaContent, String schemaName, String kafkaTopic, 
                           Integer batchSize, Integer intervalMs, 
                           boolean addGenerationTimestamp, String timestampFieldName) throws Exception {
        
        // Use defaults if not specified
        int actualBatchSize = (batchSize != null) ? batchSize : config.getDefaults().getBatchSize();
        int actualIntervalMs = (intervalMs != null) ? intervalMs : config.getDefaults().getIntervalMs();
        
        // Create schema config
        SchemaConfig schemaConfig = new SchemaConfig(schemaContent, schemaName, kafkaTopic, 
                actualBatchSize, actualIntervalMs);
        
        // Set timestamp options
        schemaConfig.setAddGenerationTimestamp(addGenerationTimestamp);
        if (timestampFieldName != null) {
            schemaConfig.setTimestampFieldName(timestampFieldName);
        }
        
        String schemaId = schemaConfig.getId();
        
        // Validate schema content
        SchemaValidationResult validationResult = schemaValidationService.validate(schemaContent);
        if (!validationResult.isValid()) {
            throw new IllegalArgumentException(String.join("; ", validationResult.getErrors()));
        }

        JsonSchema schema = validationResult.getSchema();
        
        // Create generator and sink
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        Properties props = new Properties();
        synchronized (kafkaProperties) {
            props.putAll(kafkaProperties);
        }
        
        KafkaDataSink sink = new KafkaDataSink(props, schemaConfig);
        
        // Store in maps
        synchronized (this) {
            schemaConfigs.put(schemaId, schemaConfig);
            generators.put(schemaId, generator);
            sinks.put(schemaId, sink);
        }
        
        logger.info("Added schema {} with ID {}, sending to Kafka topic {}", schemaName, schemaId, kafkaTopic);
        if (addGenerationTimestamp) {
            logger.info("Generation timestamps will be added to each message with field: {}", 
                    timestampFieldName != null ? timestampFieldName : "_generatedAt");
        }
        
        return schemaId;
    }
    
    /**
     * Starts a generator for a schema
     *
     * @param schemaId ID of the schema to start
     * @return true if started successfully, false otherwise
     */
    public synchronized boolean startGenerator(String schemaId) {
        if (!schemaConfigs.containsKey(schemaId)) {
            logger.warn("Cannot start generator for unknown schema ID: {}", schemaId);
            return false;
        }
        
        SchemaConfig config = schemaConfigs.get(schemaId);
        if (config.isActive() && !config.isPaused()) {
            logger.info("Generator for schema {} is already running", schemaId);
            return true;
        }
        
        // If paused, just unpause
        if (config.isActive() && config.isPaused()) {
            config.setPaused(false);
            logger.info("Resumed generator for schema {}", schemaId);
            return true;
        }
        
        // Start a new generator thread
        FakeDataGenerator generator = generators.get(schemaId);
        KafkaDataSink sink = sinks.get(schemaId);
        
        Thread generatorThread = new Thread(() -> {
            try {
                config.setActive(true);
                logger.info("Started generator for schema {}", schemaId);
                
                // Use the new GenerationController with timestamp support
                GenerationController controller;
                if (config.isAddGenerationTimestamp()) {
                    controller = new GenerationController(
                            generator, sink, null, null, 
                            true, config.getTimestampFieldName());
                } else {
                    controller = new GenerationController(generator, sink, null, null);
                }
                
                controller.start();
            } catch (Exception e) {
                logger.error("Error in generator thread for schema {}: {}", schemaId, e.getMessage());
            } finally {
                config.setActive(false);
                try {
                    sink.flush();
                } catch (IOException e) {
                    logger.error("Error flushing sink for schema {}: {}", schemaId, e.getMessage());
                }
            }
        });
        
        generatorThread.setName("generator-" + schemaId);
        generatorThread.setDaemon(true);
        generatorThread.start();
        
        generatorThreads.put(schemaId, generatorThread);
        
        return true;
    }
    
    /**
     * Pauses a generator
     *
     * @param schemaId ID of the schema to pause
     * @return true if paused successfully, false otherwise
     */
    public synchronized boolean pauseGenerator(String schemaId) {
        if (!schemaConfigs.containsKey(schemaId)) {
            logger.warn("Cannot pause generator for unknown schema ID: {}", schemaId);
            return false;
        }
        
        SchemaConfig config = schemaConfigs.get(schemaId);
        if (!config.isActive()) {
            logger.warn("Cannot pause generator for schema {} as it is not active", schemaId);
            return false;
        }
        
        config.setPaused(true);
        logger.info("Paused generator for schema {}", schemaId);
        return true;
    }
    
    /**
     * Stops a generator
     *
     * @param schemaId ID of the schema to stop
     * @return true if stopped successfully, false otherwise
     */
    public synchronized boolean stopGenerator(String schemaId) {
        if (!schemaConfigs.containsKey(schemaId)) {
            logger.warn("Cannot stop generator for unknown schema ID: {}", schemaId);
            return false;
        }
        
        SchemaConfig config = schemaConfigs.get(schemaId);
        if (!config.isActive()) {
            logger.info("Generator for schema {} is already stopped", schemaId);
            return true;
        }
        
        config.setActive(false);
        
        Thread generatorThread = generatorThreads.get(schemaId);
        if (generatorThread != null && generatorThread.isAlive()) {
            generatorThread.interrupt();
            try {
                generatorThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        generatorThreads.remove(schemaId);
        logger.info("Stopped generator for schema {}", schemaId);
        return true;
    }
    
    /**
     * Removes a schema and stops its generator if running
     *
     * @param schemaId ID of the schema to remove
     * @return true if removed successfully, false otherwise
     */
    public synchronized boolean removeSchema(String schemaId) {
        if (!schemaConfigs.containsKey(schemaId)) {
            logger.warn("Cannot remove unknown schema ID: {}", schemaId);
            return false;
        }
        
        // Stop the generator if it's running
        if (schemaConfigs.get(schemaId).isActive()) {
            stopGenerator(schemaId);
        }
        
        // Close the sink
        try {
            if (sinks.containsKey(schemaId)) {
                sinks.get(schemaId).close();
            }
        } catch (IOException e) {
            logger.error("Error closing sink for schema {}: {}", schemaId, e.getMessage());
        }
        
        // Remove from maps
        schemaConfigs.remove(schemaId);
        generators.remove(schemaId);
        sinks.remove(schemaId);
        
        logger.info("Removed schema {}", schemaId);
        return true;
    }
    
    /**
     * Gets a collection of all schema configurations
     *
     * @return Collection of all schema configurations
     */
    public synchronized Collection<SchemaConfig> getAllSchemaConfigs() {
        return schemaConfigs.values();
    }
    
    /**
     * Gets a schema configuration by ID
     *
     * @param schemaId ID of the schema
     * @return SchemaConfig or null if not found
     */
    public synchronized SchemaConfig getSchemaConfig(String schemaId) {
        return schemaConfigs.get(schemaId);
    }
    
    /**
     * Shuts down the schema manager and all its generators
     */
    public synchronized void shutdown() {
        // Stop all generators
        for (String schemaId : schemaConfigs.keySet()) {
            stopGenerator(schemaId);
        }
        
        // Close all sinks
        for (KafkaDataSink sink : sinks.values()) {
            try {
                sink.close();
            } catch (IOException e) {
                logger.error("Error closing sink: {}", e.getMessage());
            }
        }
        
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5000, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        // Clear all maps
        schemaConfigs.clear();
        generators.clear();
        sinks.clear();
        generatorThreads.clear();
        
        logger.info("Schema manager shut down");
    }
}
