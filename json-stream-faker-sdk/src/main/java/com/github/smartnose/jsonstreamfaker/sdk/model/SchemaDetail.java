package com.github.smartnose.jsonstreamfaker.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

/**
 * Schema with full details including content
 */
public class SchemaDetail extends Schema implements Serializable {
    
    @JsonProperty("schemaContent")
    private String schemaContent;
    
    @JsonProperty("addGenerationTimestamp")
    private boolean addGenerationTimestamp;
    
    @JsonProperty("timestampFieldName")
    private String timestampFieldName;

    public SchemaDetail() {
        super();
    }

    public String getSchemaContent() {
        return schemaContent;
    }

    public void setSchemaContent(String schemaContent) {
        this.schemaContent = schemaContent;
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

    @Override
    public String toString() {
        return "SchemaDetail{" +
                "id='" + getId() + '\'' +
                ", schemaName='" + getSchemaName() + '\'' +
                ", kafkaTopic='" + getKafkaTopic() + '\'' +
                ", active=" + isActive() +
                ", paused=" + isPaused() +
                ", messageCount=" + getMessageCount() +
                ", batchSize=" + getBatchSize() +
                ", intervalMs=" + getIntervalMs() +
                ", schemaContent='" + schemaContent + '\'' +
                ", addGenerationTimestamp=" + addGenerationTimestamp +
                ", timestampFieldName='" + timestampFieldName + '\'' +
                '}';
    }
}
