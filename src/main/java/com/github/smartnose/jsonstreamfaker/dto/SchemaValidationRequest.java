package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;

/**
 * Request body for schema validation endpoint
 */
public class SchemaValidationRequest implements Serializable {
    private String schemaContent;

    public String getSchemaContent() {
        return schemaContent;
    }

    public void setSchemaContent(String schemaContent) {
        this.schemaContent = schemaContent;
    }
}
