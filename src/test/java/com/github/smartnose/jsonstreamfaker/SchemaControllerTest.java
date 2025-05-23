package com.github.smartnose.jsonstreamfaker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class SchemaControllerTest {

    @Mock
    private SchemaManager schemaManager;

    @Mock
    private JsonStreamFakerConfig config;

    @Mock
    private JsonStreamFakerConfig.Kafka kafkaConfig;

    @Mock
    private JsonStreamFakerConfig.Defaults defaultsConfig;

    @InjectMocks
    private SchemaController schemaController;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        
        // Setup default config values
        when(config.getKafka()).thenReturn(kafkaConfig);
        when(config.getDefaults()).thenReturn(defaultsConfig);
        when(kafkaConfig.getDefaultBootstrapServers()).thenReturn("localhost:9092");
        when(kafkaConfig.isAutoCreateTopics()).thenReturn(true);
        when(defaultsConfig.getBatchSize()).thenReturn(100);
        when(defaultsConfig.getIntervalMs()).thenReturn(1000);
    }

    @Test
    public void testGetAllSchemas() {
        // Prepare test data
        List<SchemaConfig> schemas = Arrays.asList(
            createSampleSchemaConfig("schema1"),
            createSampleSchemaConfig("schema2")
        );
        
        // Setup mock behavior
        when(schemaManager.getAllSchemaConfigs()).thenReturn(schemas);
        
        // Call method under test
        ResponseEntity<Collection<SchemaConfig>> response = schemaController.getAllSchemas();
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
        assertTrue(response.getBody().containsAll(schemas));
        
        // Verify interactions
        verify(schemaManager, times(1)).getAllSchemaConfigs();
    }

    @Test
    public void testGetSchema_Found() {
        // Prepare test data
        String schemaId = "test-schema-id";
        SchemaConfig sampleSchema = createSampleSchemaConfig(schemaId);
        
        // Setup mock behavior
        when(schemaManager.getSchemaConfig(schemaId)).thenReturn(sampleSchema);
        
        // Call method under test
        ResponseEntity<SchemaConfig> response = schemaController.getSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(sampleSchema, response.getBody());
        
        // Verify interactions
        verify(schemaManager, times(1)).getSchemaConfig(schemaId);
    }

    @Test
    public void testGetSchema_NotFound() {
        // Prepare test data
        String schemaId = "non-existent-schema";
        
        // Setup mock behavior
        when(schemaManager.getSchemaConfig(schemaId)).thenReturn(null);
        
        // Call method under test
        ResponseEntity<SchemaConfig> response = schemaController.getSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        
        // Verify interactions
        verify(schemaManager, times(1)).getSchemaConfig(schemaId);
    }

    @Test
    public void testAddSchema_Success() throws Exception {
        // Prepare test data
        Map<String, Object> request = new HashMap<>();
        request.put("schemaContent", "{\"type\": \"object\", \"properties\": {}}");
        request.put("schemaName", "Test Schema");
        request.put("kafkaTopic", "test-topic");
        request.put("batchSize", 50);
        request.put("intervalMs", 500);
        request.put("autoStart", true);
        
        String expectedSchemaId = "test-add-schema-id";
        
        // Setup mock behavior - mock the 7-parameter version that's called by the controller
        // Use a spy to track the actual parameters received
        doReturn(expectedSchemaId).when(schemaManager).addSchema(
            anyString(), 
            anyString(), 
            anyString(),
            any(Integer.class), 
            any(Integer.class),
            anyBoolean(),
            any()  // Use any() for the timestampFieldName to be more flexible
        );
        when(schemaManager.startGenerator(expectedSchemaId)).thenReturn(true);
        
        // Call method under test
        ResponseEntity<?> response = schemaController.addSchema(request);
        
        // Debug output - print the response if it's an error
        System.out.println("Response status: " + response.getStatusCode());
        System.out.println("Response body: " + response.getBody());
        
        // Verify results
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        Map<String, String> responseBody = (Map<String, String>) response.getBody();
        assertEquals(expectedSchemaId, responseBody.get("id"));
        assertEquals("Schema added successfully", responseBody.get("message"));
    }

    @Test
    public void testAddSchema_MissingRequiredFields() throws Exception {
        // Prepare test data with missing required fields
        Map<String, Object> request = new HashMap<>();
        request.put("schemaName", "Test Schema");
        // Missing schemaContent and kafkaTopic
        
        // Call method under test
        ResponseEntity<?> response = schemaController.addSchema(request);
        
        // Verify results
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Missing required parameters. Required: schemaContent, schemaName, kafkaTopic", response.getBody());
        
        // Verify no interactions with schema manager
        verify(schemaManager, never()).addSchema(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    public void testUpdateKafkaProperties_Success() {
        // Prepare test data
        Map<String, String> properties = new HashMap<>();
        properties.put("bootstrap.servers", "localhost:9092");
        properties.put("acks", "all");
        
        // Call method under test
        ResponseEntity<String> response = schemaController.updateKafkaProperties(properties);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Kafka properties updated successfully", response.getBody());
        
        // Verify interactions
        verify(schemaManager).setKafkaProperties(any(Properties.class));
    }

    @Test
    public void testStartGenerator_Success() {
        // Prepare test data
        String schemaId = "test-schema-id";
        
        // Setup mock behavior
        when(schemaManager.startGenerator(schemaId)).thenReturn(true);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.startGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Generator started successfully", response.getBody());
        
        // Verify interactions
        verify(schemaManager).startGenerator(schemaId);
    }

    @Test
    public void testStartGenerator_NotFound() {
        // Prepare test data
        String schemaId = "non-existent-schema";
        
        // Setup mock behavior
        when(schemaManager.startGenerator(schemaId)).thenReturn(false);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.startGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Schema not found or could not be started", response.getBody());
        
        // Verify interactions
        verify(schemaManager).startGenerator(schemaId);
    }

    @Test
    public void testPauseGenerator_Success() {
        // Prepare test data
        String schemaId = "test-schema-id";
        
        // Setup mock behavior
        when(schemaManager.pauseGenerator(schemaId)).thenReturn(true);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.pauseGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Generator paused successfully", response.getBody());
        
        // Verify interactions
        verify(schemaManager).pauseGenerator(schemaId);
    }

    @Test
    public void testPauseGenerator_NotFound() {
        // Prepare test data
        String schemaId = "non-existent-schema";
        
        // Setup mock behavior
        when(schemaManager.pauseGenerator(schemaId)).thenReturn(false);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.pauseGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Schema not found or could not be paused", response.getBody());
        
        // Verify interactions
        verify(schemaManager).pauseGenerator(schemaId);
    }

    @Test
    public void testStopGenerator_Success() {
        // Prepare test data
        String schemaId = "test-schema-id";
        
        // Setup mock behavior
        when(schemaManager.stopGenerator(schemaId)).thenReturn(true);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.stopGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Generator stopped successfully", response.getBody());
        
        // Verify interactions
        verify(schemaManager).stopGenerator(schemaId);
    }

    @Test
    public void testStopGenerator_NotFound() {
        // Prepare test data
        String schemaId = "non-existent-schema";
        
        // Setup mock behavior
        when(schemaManager.stopGenerator(schemaId)).thenReturn(false);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.stopGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Schema not found or could not be stopped", response.getBody());
        
        // Verify interactions
        verify(schemaManager).stopGenerator(schemaId);
    }

    @Test
    public void testDeleteSchema_Success() {
        // Prepare test data
        String schemaId = "test-schema-id";
        
        // Setup mock behavior
        when(schemaManager.removeSchema(schemaId)).thenReturn(true);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.deleteSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Schema removed successfully", response.getBody());
        
        // Verify interactions
        verify(schemaManager).removeSchema(schemaId);
    }

    @Test
    public void testDeleteSchema_NotFound() {
        // Prepare test data
        String schemaId = "non-existent-schema";
        
        // Setup mock behavior
        when(schemaManager.removeSchema(schemaId)).thenReturn(false);
        
        // Call method under test
        ResponseEntity<String> response = schemaController.deleteSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Schema not found or could not be removed", response.getBody());
        
        // Verify interactions
        verify(schemaManager).removeSchema(schemaId);
    }

    @Test
    public void testGetStatus() {
        // Prepare test data
        List<SchemaConfig> schemas = Arrays.asList(
            createSampleSchemaConfig("schema1"),
            createSampleSchemaConfig("schema2")
        );
        
        // Setup mock behavior
        when(schemaManager.getAllSchemaConfigs()).thenReturn(schemas);
        
        // Call method under test
        ResponseEntity<Collection<SchemaConfig>> response = schemaController.getStatus();
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
        assertTrue(response.getBody().containsAll(schemas));
        
        // Verify interactions
        verify(schemaManager).getAllSchemaConfigs();
    }

    @Test
    public void testGetConfig() {
        // Call method under test
        ResponseEntity<Map<String, Object>> response = schemaController.getConfig();
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> responseBody = response.getBody();
        
        // Check Kafka config
        Map<String, Object> kafkaConfig = (Map<String, Object>) responseBody.get("kafka");
        assertEquals("localhost:9092", kafkaConfig.get("defaultBootstrapServers"));
        assertEquals(true, kafkaConfig.get("autoCreateTopics"));
        
        // Check defaults config
        Map<String, Object> defaultsConfig = (Map<String, Object>) responseBody.get("defaults");
        assertEquals(100, defaultsConfig.get("batchSize"));
        assertEquals(1000, defaultsConfig.get("intervalMs"));
    }

    // Helper method to create sample SchemaConfig for testing
    private SchemaConfig createSampleSchemaConfig(String id) {
        // Create a basic schema content with an object that has an ID and name property
        String schemaContent = "{\n" +
                "  \"type\": \"object\",\n" +
                "  \"properties\": {\n" +
                "    \"id\": {\n" +
                "      \"type\": \"string\",\n" +
                "      \"faker\": \"uuid\"\n" +
                "    },\n" +
                "    \"name\": {\n" +
                "      \"type\": \"string\",\n" +
                "      \"faker\": \"name\"\n" +
                "    }\n" +
                "  }\n" +
                "}";
        
        // Use the SchemaConfig constructor with required parameters
        SchemaConfig config = new SchemaConfig(
            schemaContent,
            "Test Schema " + id,
            "test-topic-" + id,
            100,  // batchSize
            1000  // intervalMs
        );
        
        // Set active/paused state if needed for specific tests
        try {
            // Since id is final in SchemaConfig but we need to use our test ID,
            // we still need to use reflection for that field only
            java.lang.reflect.Field idField = SchemaConfig.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(config, id);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return config;
    }
}