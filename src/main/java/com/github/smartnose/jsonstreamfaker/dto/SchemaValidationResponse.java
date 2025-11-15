package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Response returned after validating a schema
 */
public class SchemaValidationResponse implements Serializable {
    private final boolean valid;
    private final List<String> errors;
    private final Map<String, Object> schemaSummary;

    public SchemaValidationResponse(boolean valid, List<String> errors, Map<String, Object> schemaSummary) {
        this.valid = valid;
        this.errors = errors;
        this.schemaSummary = schemaSummary;
    }

    public boolean isValid() {
        return valid;
    }

    public List<String> getErrors() {
        return errors;
    }

    public Map<String, Object> getSchemaSummary() {
        return schemaSummary;
    }
}
