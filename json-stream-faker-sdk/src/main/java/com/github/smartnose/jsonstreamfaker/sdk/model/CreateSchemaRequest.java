package com.github.smartnose.jsonstreamfaker.sdk.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

/**
 * Request model for creating a new schema
 */
public class CreateSchemaRequest implements Serializable {
    
    @JsonProperty("schemaName")
    private String schemaName;
    
    @JsonProperty("kafkaTopic")
    private String kafkaTopic;
    
    @JsonProperty("schemaContent")
    private String schemaContent;
    
    @JsonProperty("batchSize")
    private Integer batchSize;
    
    @JsonProperty("intervalMs")
    private Integer intervalMs;
    
    @JsonProperty("autoStart")
    private boolean autoStart;
    
    @JsonProperty("addGenerationTimestamp")
    private boolean addGenerationTimestamp;
    
    @JsonProperty("timestampFieldName")
    private String timestampFieldName;

    public CreateSchemaRequest() {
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

    // Builder pattern for easier object construction
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private CreateSchemaRequest request = new CreateSchemaRequest();

        public Builder schemaName(String schemaName) {
            request.setSchemaName(schemaName);
            return this;
        }

        public Builder kafkaTopic(String kafkaTopic) {
            request.setKafkaTopic(kafkaTopic);
            return this;
        }

        public Builder schemaContent(String schemaContent) {
            request.setSchemaContent(schemaContent);
            return this;
        }

        public Builder batchSize(Integer batchSize) {
            request.setBatchSize(batchSize);
            return this;
        }

        public Builder intervalMs(Integer intervalMs) {
            request.setIntervalMs(intervalMs);
            return this;
        }

        public Builder autoStart(boolean autoStart) {
            request.setAutoStart(autoStart);
            return this;
        }

        public Builder addGenerationTimestamp(boolean addGenerationTimestamp) {
            request.setAddGenerationTimestamp(addGenerationTimestamp);
            return this;
        }

        public Builder timestampFieldName(String timestampFieldName) {
            request.setTimestampFieldName(timestampFieldName);
            return this;
        }

        public CreateSchemaRequest build() {
            return request;
        }
    }
}
