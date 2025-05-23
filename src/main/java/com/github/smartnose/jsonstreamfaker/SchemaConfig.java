package com.github.smartnose.jsonstreamfaker;

import java.util.UUID;

/**
 * Configuration for a schema and its associated Kafka topic
 */
public class SchemaConfig {
    private final String id;
    private final String schemaContent;
    private final String schemaName;
    private final String kafkaTopic;
    private final int batchSize;
    private final int intervalMs;
    private boolean active;
    private boolean paused;
    private long messageCount;
    private boolean addGenerationTimestamp;
    private String timestampFieldName;

    public SchemaConfig(String schemaContent, String schemaName, String kafkaTopic, int batchSize, int intervalMs) {
        this.id = UUID.randomUUID().toString();
        this.schemaContent = schemaContent;
        this.schemaName = schemaName;
        this.kafkaTopic = kafkaTopic;
        this.batchSize = batchSize;
        this.intervalMs = intervalMs;
        this.active = false;
        this.paused = false;
        this.messageCount = 0;
        this.addGenerationTimestamp = false;
        this.timestampFieldName = "_generatedAt";
    }

    public String getId() {
        return id;
    }

    public String getSchemaContent() {
        return schemaContent;
    }

    public String getSchemaName() {
        return schemaName;
    }

    public String getKafkaTopic() {
        return kafkaTopic;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public int getIntervalMs() {
        return intervalMs;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public long getMessageCount() {
        return messageCount;
    }

    public void incrementMessageCount() {
        this.messageCount++;
    }

    public void incrementMessageCount(long count) {
        this.messageCount += count;
    }

    /**
     * Whether to add a generation timestamp to each message
     */
    public boolean isAddGenerationTimestamp() {
        return addGenerationTimestamp;
    }

    /**
     * Set whether to add a generation timestamp to each message
     */
    public void setAddGenerationTimestamp(boolean addGenerationTimestamp) {
        this.addGenerationTimestamp = addGenerationTimestamp;
    }

    /**
     * Get the field name for the generation timestamp
     */
    public String getTimestampFieldName() {
        return timestampFieldName;
    }

    /**
     * Set the field name for the generation timestamp
     */
    public void setTimestampFieldName(String timestampFieldName) {
        this.timestampFieldName = timestampFieldName;
    }
}