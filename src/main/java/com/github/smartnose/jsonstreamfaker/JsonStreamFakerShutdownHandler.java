package com.github.smartnose.jsonstreamfaker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.stereotype.Component;

/**
 * Provides graceful shutdown capabilities for the JSON Stream Faker Service
 */
@Component
public class JsonStreamFakerShutdownHandler implements ApplicationListener<ContextClosedEvent> {
    
    private static final Logger logger = LoggerFactory.getLogger(JsonStreamFakerShutdownHandler.class);
    
    private final SchemaManager schemaManager;
    
    @Autowired
    public JsonStreamFakerShutdownHandler(SchemaManager schemaManager) {
        this.schemaManager = schemaManager;
    }
    
    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        logger.info("Application shutdown detected. Shutting down schema generators gracefully...");
        schemaManager.shutdown();
        logger.info("Schema generators have been shut down gracefully");
    }
}