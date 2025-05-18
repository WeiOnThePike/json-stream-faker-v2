package com.github.smartnose.jsonstreamfaker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator that includes information about the JSON Stream Faker Service
 */
@Component
public class JsonStreamFakerHealthIndicator implements HealthIndicator {
    
    private final SchemaManager schemaManager;
    
    @Autowired
    public JsonStreamFakerHealthIndicator(SchemaManager schemaManager) {
        this.schemaManager = schemaManager;
    }
    
    @Override
    public Health health() {
        try {
            int totalSchemas = schemaManager.getAllSchemaConfigs().size();
            long activeSchemas = schemaManager.getAllSchemaConfigs().stream()
                    .filter(SchemaConfig::isActive)
                    .count();
            long totalMessages = schemaManager.getAllSchemaConfigs().stream()
                    .mapToLong(SchemaConfig::getMessageCount)
                    .sum();
            
            return Health.up()
                    .withDetail("totalSchemas", totalSchemas)
                    .withDetail("activeSchemas", activeSchemas)
                    .withDetail("totalMessages", totalMessages)
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}