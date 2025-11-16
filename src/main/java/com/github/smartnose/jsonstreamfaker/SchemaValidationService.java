package com.github.smartnose.jsonstreamfaker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates schema payloads before they are registered with the service
 */
@Service
public class SchemaValidationService {
    private static final Logger logger = LoggerFactory.getLogger(SchemaValidationService.class);

    /**
     * Validate the provided schema content and return details about the parsed schema or errors.
     */
    public SchemaValidationResult validate(String schemaContent) {
        List<String> errors = new ArrayList<>();

        if (schemaContent == null || schemaContent.isBlank()) {
            errors.add("schemaContent must not be null or empty");
            return SchemaValidationResult.failure(errors);
        }

        try {
            SchemaParser parser = new SchemaParser(schemaContent);
            JsonSchema schema = parser.parse();

            if (schema.getFields() == null || schema.getFields().isEmpty()) {
                errors.add("Schema must declare at least one property under 'properties'");
                return SchemaValidationResult.failure(errors);
            }

            return SchemaValidationResult.success(schema);
        } catch (IllegalArgumentException e) {
            logger.debug("Schema validation failed: {}", e.getMessage());
            errors.add(e.getMessage());
        } catch (IOException e) {
            logger.debug("Schema validation failed due to IO error", e);
            errors.add("Unable to parse JSON schema: " + e.getMessage());
        }

        if (errors.isEmpty()) {
            errors.add("Unknown schema validation error");
        }

        return SchemaValidationResult.failure(errors);
    }
}
