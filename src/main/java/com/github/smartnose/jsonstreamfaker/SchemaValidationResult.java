package com.github.smartnose.jsonstreamfaker;

import java.util.Collections;
import java.util.List;

/**
 * Result of validating a schema payload
 */
public class SchemaValidationResult {
    private final boolean valid;
    private final List<String> errors;
    private final JsonSchema schema;

    private SchemaValidationResult(boolean valid, List<String> errors, JsonSchema schema) {
        this.valid = valid;
        this.errors = errors != null ? Collections.unmodifiableList(errors) : List.of();
        this.schema = schema;
    }

    public static SchemaValidationResult success(JsonSchema schema) {
        return new SchemaValidationResult(true, List.of(), schema);
    }

    public static SchemaValidationResult failure(List<String> errors) {
        return new SchemaValidationResult(false, errors, null);
    }

    public boolean isValid() {
        return valid;
    }

    public List<String> getErrors() {
        return errors;
    }

    public JsonSchema getSchema() {
        return schema;
    }
}
