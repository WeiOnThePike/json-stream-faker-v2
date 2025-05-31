package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;

/**
 * DTO for creating a new schema
 */
public class CreateSchemaDto implements Serializable {
    private String schemaName;
    private String kafkaTopic;
    private String schemaContent;
    private Integer batchSize;
    private Integer intervalMs;
    private boolean autoStart;
    private boolean addGenerationTimestamp;
    private String timestampFieldName;

    // Default constructor for JSON serialization/deserialization
    public CreateSchemaDto() {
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

    public String getSchemaContent() {
        return schemaContent;
    }

    public void setSchemaContent(String schemaContent) {
        this.schemaContent = schemaContent;
    }

    public Integer getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(Integer batchSize) {
        this.batchSize = batchSize;
    }

    public Integer getIntervalMs() {
        return intervalMs;
    }

    public void setIntervalMs(Integer intervalMs) {
        this.intervalMs = intervalMs;
    }

    public boolean isAutoStart() {
        return autoStart;
    }

    public void setAutoStart(boolean autoStart) {
        this.autoStart = autoStart;
    }

    public boolean isAddGenerationTimestamp() {
        return addGenerationTimestamp;
    }

    public void setAddGenerationTimestamp(boolean addGenerationTimestamp) {
        this.addGenerationTimestamp = addGenerationTimestamp;
    }

    public String getTimestampFieldName() {
        return timestampFieldName;
    }

    public void setTimestampFieldName(String timestampFieldName) {
        this.timestampFieldName = timestampFieldName;
    }
}