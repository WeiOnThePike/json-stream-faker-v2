package com.github.smartnose.jsonstreamfaker;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.CreateTopicsResult;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * A data sink that sends JSON objects to a Kafka topic
 */
public class KafkaDataSink implements DataSink {
    private static final Logger logger = LoggerFactory.getLogger(KafkaDataSink.class);
    
    private final Producer<String, String> producer;
    private final String topic;
    private final int batchSize;
    private final int intervalMs;
    private final List<JSONObject> batch;
    private final ScheduledExecutorService scheduler;
    private final SchemaConfig schemaConfig;
    private int batchCounter = 0;
    private int messagesSinceLastLog = 0;
    private static final int LOG_FREQUENCY = 50;
    
    /**
     * Creates a Kafka data sink for a specific schema
     *
     * @param kafkaProps The Kafka properties
     * @param schemaConfig The schema configuration
     * @throws IOException If there is an error connecting to Kafka
     */
    public KafkaDataSink(Properties kafkaProps, SchemaConfig schemaConfig) throws IOException {
        this.topic = schemaConfig.getKafkaTopic();
        this.schemaConfig = schemaConfig;
        
        // Set default serializers if not specified
        if (!kafkaProps.containsKey("key.serializer")) {
            kafkaProps.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        }
        if (!kafkaProps.containsKey("value.serializer")) {
            kafkaProps.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer");
        }
        
        // Check if topic exists and create it if needed
        if (!topicExists(kafkaProps, topic)) {
            createTopic(kafkaProps, topic, 1, (short)1);
            logger.info("Created Kafka topic: {}", topic);
        }
        
        this.producer = new KafkaProducer<>(kafkaProps);
        this.batchSize = schemaConfig.getBatchSize();
        this.intervalMs = schemaConfig.getIntervalMs();
        this.batch = new ArrayList<>();
        this.scheduler = Executors.newScheduledThreadPool(1);
        
        // Schedule periodic batch flush
        this.scheduler.scheduleAtFixedRate(this::flushBatch, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
    }
    
    @Override
    public synchronized void send(JSONObject jsonObject) throws IOException {
        if (schemaConfig.isPaused() || !schemaConfig.isActive()) {
            return; // Skip if paused or not active
        }
        
        batch.add(jsonObject);
        schemaConfig.incrementMessageCount();
        
        if (batch.size() >= batchSize) {
            flushBatch();
        }
    }
    
    private synchronized void flushBatch() {
        if (batch.isEmpty()) {
            return;
        }
        
        try {
            for (JSONObject json : batch) {
                String key = java.util.UUID.randomUUID().toString();
                ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, json.toString());
                
                // Send synchronously for simplicity
                producer.send(record).get();
            }
            
            int currentBatchSize = batch.size();
            messagesSinceLastLog += currentBatchSize;
            batchCounter++;
            
            if (batchCounter >= LOG_FREQUENCY) {
                logger.info("Sent {} messages in {} batches to Kafka topic {}", messagesSinceLastLog, LOG_FREQUENCY, topic);
                batchCounter = 0;
                messagesSinceLastLog = 0;
            }
            
            batch.clear();
        } catch (InterruptedException | ExecutionException e) {
            logger.error("Error sending batch to Kafka for topic {}: {}", topic, e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
    
    @Override
    public synchronized void flush() throws IOException {
        if (!batch.isEmpty()) {
            flushBatch();
        }
        
        // Log any remaining messages if we've collected some but haven't logged yet
        if (batchCounter > 0 && messagesSinceLastLog > 0) {
            logger.info("Sent {} messages in {} batches to Kafka topic {}", messagesSinceLastLog, batchCounter, topic);
            batchCounter = 0;
            messagesSinceLastLog = 0;
        }
        
        producer.flush();
    }
    
    @Override
    public void close() throws IOException {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5000, TimeUnit.MILLISECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        flush();
        producer.close();
    }
    
    private boolean topicExists(Properties props, String topic) throws IOException {
        try (AdminClient adminClient = AdminClient.create(props)) {
            ListTopicsResult topics = adminClient.listTopics();
            Set<String> names = topics.names().get();
            return names.contains(topic);
        } catch (InterruptedException | ExecutionException e) {
            throw new IOException("Error checking if topic exists", e);
        }
    }
    
    private void createTopic(Properties props, String topic, int numPartitions, short replicationFactor) throws IOException {
        try (AdminClient adminClient = AdminClient.create(props)) {
            NewTopic newTopic = new NewTopic(topic, numPartitions, replicationFactor);
            CreateTopicsResult result = adminClient.createTopics(Collections.singleton(newTopic));
            result.all().get();
        } catch (InterruptedException | ExecutionException e) {
            throw new IOException("Error creating topic", e);
        }
    }
}