package com.github.smartnose.jsonstreamfaker.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

/**
 * Schema basic information response
 */
public class Schema implements Serializable {
    
    @JsonProperty("id")
    private String id;
    
    @JsonProperty("schemaName")
    private String schemaName;
    
    @JsonProperty("kafkaTopic")
    private String kafkaTopic;
    
    @JsonProperty("active")
    private boolean active;
    
    @JsonProperty("paused")
    private boolean paused;
    
    @JsonProperty("messageCount")
    private long messageCount;
    
    @JsonProperty("batchSize")
    private int batchSize;
    
    @JsonProperty("intervalMs")
    private int intervalMs;

    public Schema() {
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

    @Override
    public String toString() {
        return "Schema{" +
                "id='" + id + '\'' +
                ", schemaName='" + schemaName + '\'' +
                ", kafkaTopic='" + kafkaTopic + '\'' +
                ", active=" + active +
                ", paused=" + paused +
                ", messageCount=" + messageCount +
                ", batchSize=" + batchSize +
                ", intervalMs=" + intervalMs +
                '}';
    }
}
