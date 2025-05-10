package com.github.smartnose.jsonstreamfaker;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for the JSON Stream Faker application
 */
@Configuration
@ConfigurationProperties(prefix = "json-stream-faker")
public class JsonStreamFakerConfig {
    
    private Kafka kafka = new Kafka();
    private Defaults defaults = new Defaults();
    
    public static class Kafka {
        private String defaultBootstrapServers = "localhost:9092";
        private boolean autoCreateTopics = true;
        
        public String getDefaultBootstrapServers() {
            return defaultBootstrapServers;
        }
        
        public void setDefaultBootstrapServers(String defaultBootstrapServers) {
            this.defaultBootstrapServers = defaultBootstrapServers;
        }
        
        public boolean isAutoCreateTopics() {
            return autoCreateTopics;
        }
        
        public void setAutoCreateTopics(boolean autoCreateTopics) {
            this.autoCreateTopics = autoCreateTopics;
        }
    }
    
    public static class Defaults {
        private int batchSize = 100;
        private int intervalMs = 1000;
        
        public int getBatchSize() {
            return batchSize;
        }
        
        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }
        
        public int getIntervalMs() {
            return intervalMs;
        }
        
        public void setIntervalMs(int intervalMs) {
            this.intervalMs = intervalMs;
        }
    }
    
    public Kafka getKafka() {
        return kafka;
    }
    
    public void setKafka(Kafka kafka) {
        this.kafka = kafka;
    }
    
    public Defaults getDefaults() {
        return defaults;
    }
    
    public void setDefaults(Defaults defaults) {
        this.defaults = defaults;
    }
}