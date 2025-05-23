package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;

/**
 * DTO representing a schema's basic information
 */
public class SchemaDto implements Serializable {
    private String id;
    private String schemaName;
    private String kafkaTopic;
    private boolean active;
    private boolean paused;
    private long messageCount;
    private int batchSize;
    private int intervalMs;

    // Default constructor for JSON serialization/deserialization
    public SchemaDto() {
    }

    public SchemaDto(String id, String schemaName, String kafkaTopic, boolean active, 
                    boolean paused, long messageCount, int batchSize, int intervalMs) {
        this.id = id;
        this.schemaName = schemaName;
        this.kafkaTopic = kafkaTopic;
        this.active = active;
        this.paused = paused;
        this.messageCount = messageCount;
        this.batchSize = batchSize;
        this.intervalMs = intervalMs;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSchemaName() {
        return schemaName;
    }

    public void setSchemaName(String schemaName) {
        this.schemaName = schemaName;
    }

    public String getKafkaTopic() {
        return kafkaTopic;
    }

    public void setKafkaTopic(String kafkaTopic) {
        this.kafkaTopic = kafkaTopic;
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

    public void setMessageCount(long messageCount) {
        this.messageCount = messageCount;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public int getIntervalMs() {
        return intervalMs;
    }

    public void setIntervalMs(int intervalMs) {
        this.intervalMs = intervalMs;
    }
}