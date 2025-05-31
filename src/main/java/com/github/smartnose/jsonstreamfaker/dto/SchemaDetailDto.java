package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;

/**
 * DTO representing a schema with full details including the schema content
 */
public class SchemaDetailDto extends SchemaDto implements Serializable {
    private String schemaContent;
    private boolean addGenerationTimestamp;
    private String timestampFieldName;

    // Default constructor for JSON serialization/deserialization
    public SchemaDetailDto() {
        super();
    }

    public SchemaDetailDto(String id, String schemaName, String kafkaTopic, boolean active,
                          boolean paused, long messageCount, int batchSize, int intervalMs,
                          String schemaContent, boolean addGenerationTimestamp, String timestampFieldName) {
        super(id, schemaName, kafkaTopic, active, paused, messageCount, batchSize, intervalMs);
        this.schemaContent = schemaContent;
        this.addGenerationTimestamp = addGenerationTimestamp;
        this.timestampFieldName = timestampFieldName;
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
}