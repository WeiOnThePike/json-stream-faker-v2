package com.github.smartnose.jsonstreamfaker.config;

import com.github.smartnose.jsonstreamfaker.SchemaManager;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

/**
 * Test configuration that mocks Kafka dependencies to avoid connection issues during tests
 */
@TestConfiguration
@Profile("test")
public class TestKafkaConfig {

    @Bean
    @Primary
    public SchemaManager mockSchemaManager() {
        return Mockito.mock(SchemaManager.class);
    }
}
