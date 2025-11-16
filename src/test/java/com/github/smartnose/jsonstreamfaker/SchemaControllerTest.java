package com.github.smartnose.jsonstreamfaker;

import com.github.smartnose.jsonstreamfaker.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.*;
import java.util.stream.Collectors;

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

    @Mock
    private SchemaValidationService schemaValidationService;

    @Mock
    private SchemaMetadataService schemaMetadataService;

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
    public void testGetMetadata() {
        SchemaMetadataResponse responseBody = new SchemaMetadataResponse(List.of(), List.of(), Map.of());
        when(schemaMetadataService.getMetadata()).thenReturn(responseBody);

        ResponseEntity<SchemaMetadataResponse> response = schemaController.getMetadata();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertSame(responseBody, response.getBody());
        verify(schemaMetadataService).getMetadata();
    }

    @Test
    public void testValidateSchema_Success() {
        SchemaValidationRequest request = new SchemaValidationRequest();
        request.setSchemaContent("{\"type\":\"object\",\"properties\":{\"id\":{\"type\":\"string\"}}}");

        JsonSchema.FieldDefinition field = new JsonSchema.FieldDefinition("string", null, Map.of(), null, null);
        JsonSchema schema = new JsonSchema("object", Map.of("id", field));
        when(schemaValidationService.validate(anyString()))
                .thenReturn(SchemaValidationResult.success(schema));

        ResponseEntity<SchemaValidationResponse> response = schemaController.validateSchema(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isValid());
        assertNotNull(response.getBody().getSchemaSummary());
        verify(schemaValidationService).validate(request.getSchemaContent());
    }

    @Test
    public void testValidateSchema_Invalid() {
        SchemaValidationRequest request = new SchemaValidationRequest();
        request.setSchemaContent("invalid json");

        when(schemaValidationService.validate(anyString()))
                .thenReturn(SchemaValidationResult.failure(List.of("error")));

        ResponseEntity<SchemaValidationResponse> response = schemaController.validateSchema(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isValid());
        assertEquals(List.of("error"), response.getBody().getErrors());
    }

    @Test
    public void testValidateSchema_MissingContent() {
        SchemaValidationRequest request = new SchemaValidationRequest();

        ResponseEntity<SchemaValidationResponse> response = schemaController.validateSchema(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isValid());
        assertEquals(List.of("schemaContent is required"), response.getBody().getErrors());
        verifyNoInteractions(schemaValidationService);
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
        ResponseEntity<List<SchemaDto>> response = schemaController.getAllSchemas();
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
        // Verify IDs match those in the test data
        List<String> responseIds = response.getBody().stream().map(SchemaDto::getId).collect(Collectors.toList());
        List<String> expectedIds = schemas.stream().map(SchemaConfig::getId).collect(Collectors.toList());
        assertTrue(responseIds.containsAll(expectedIds));
        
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
        ResponseEntity<SchemaDetailDto> response = schemaController.getSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(schemaId, response.getBody().getId());
        assertEquals(sampleSchema.getSchemaName(), response.getBody().getSchemaName());
        assertEquals(sampleSchema.getKafkaTopic(), response.getBody().getKafkaTopic());
        assertEquals(sampleSchema.getSchemaContent(), response.getBody().getSchemaContent());
        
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
        ResponseEntity<SchemaDetailDto> response = schemaController.getSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        
        // Verify interactions
        verify(schemaManager, times(1)).getSchemaConfig(schemaId);
    }

    @Test
    public void testAddSchema_Success() throws Exception {
        // Prepare test data
        CreateSchemaDto createDto = new CreateSchemaDto();
        createDto.setSchemaContent("{\"type\": \"object\", \"properties\": {}}");
        createDto.setSchemaName("Test Schema");
        createDto.setKafkaTopic("test-topic");
        createDto.setBatchSize(50);
        createDto.setIntervalMs(500);
        createDto.setAutoStart(true);
        
        String expectedSchemaId = "test-add-schema-id";
        
        // Create a mock SchemaConfig that will be returned by getSchemaConfig
        SchemaConfig mockConfig = mock(SchemaConfig.class);
        when(mockConfig.getId()).thenReturn(expectedSchemaId);
        when(mockConfig.getSchemaName()).thenReturn(createDto.getSchemaName());
        when(mockConfig.getKafkaTopic()).thenReturn(createDto.getKafkaTopic());
        when(mockConfig.getSchemaContent()).thenReturn(createDto.getSchemaContent());
        when(mockConfig.getBatchSize()).thenReturn(createDto.getBatchSize());
        when(mockConfig.getIntervalMs()).thenReturn(createDto.getIntervalMs());
        when(mockConfig.isActive()).thenReturn(false);
        when(mockConfig.isPaused()).thenReturn(false);
        when(mockConfig.getMessageCount()).thenReturn(0L);
        when(mockConfig.isAddGenerationTimestamp()).thenReturn(false);
        when(mockConfig.getTimestampFieldName()).thenReturn(null);
        
        // Setup mock behavior - mock the 7-parameter version that's called by the controller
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
        when(schemaManager.getSchemaConfig(expectedSchemaId)).thenReturn(mockConfig);
        
        // Call method under test
        ResponseEntity<?> response = schemaController.addSchema(createDto);
        
        // Verify results
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        SchemaDetailDto responseBody = (SchemaDetailDto) response.getBody();
        assertNotNull(responseBody);
        assertEquals(expectedSchemaId, responseBody.getId());
        assertEquals(createDto.getSchemaName(), responseBody.getSchemaName());
        assertEquals(createDto.getKafkaTopic(), responseBody.getKafkaTopic());
        assertEquals(createDto.getSchemaContent(), responseBody.getSchemaContent());
    }

    @Test
    public void testAddSchema_MissingRequiredFields() throws Exception {
        // Prepare test data with missing required fields
        CreateSchemaDto createDto = new CreateSchemaDto();
        createDto.setSchemaName("Test Schema");
        // Missing schemaContent and kafkaTopic
        
        // Call method under test
        ResponseEntity<?> response = schemaController.addSchema(createDto);
        
        // Verify results
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiResponseDto responseBody = (ApiResponseDto) response.getBody();
        assertNotNull(responseBody);
        assertEquals("Missing required parameters. Required: schemaContent, schemaName, kafkaTopic", responseBody.getMessage());
        assertFalse(responseBody.isSuccess());
        
        // Verify no interactions with schema manager for adding schema
        verify(schemaManager, never()).addSchema(
            anyString(), anyString(), anyString(), 
            any(Integer.class), any(Integer.class),
            anyBoolean(), anyString());
    }

    @Test
    public void testUpdateKafkaProperties_Success() {
        // Prepare test data
        Map<String, String> properties = new HashMap<>();
        properties.put("bootstrap.servers", "localhost:9092");
        properties.put("acks", "all");
        
        // Call method under test
        ResponseEntity<ApiResponseDto> response = schemaController.updateKafkaProperties(properties);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Kafka properties updated successfully", responseBody.getMessage());
        assertTrue(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.startGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Generator started successfully", responseBody.getMessage());
        assertTrue(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.startGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Schema not found or could not be started", responseBody.getMessage());
        assertFalse(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.pauseGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Generator paused successfully", responseBody.getMessage());
        assertTrue(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.pauseGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Schema not found or could not be paused", responseBody.getMessage());
        assertFalse(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.stopGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Generator stopped successfully", responseBody.getMessage());
        assertTrue(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.stopGenerator(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Schema not found or could not be stopped", responseBody.getMessage());
        assertFalse(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.deleteSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Schema removed successfully", responseBody.getMessage());
        assertTrue(responseBody.isSuccess());
        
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
        ResponseEntity<ApiResponseDto> response = schemaController.deleteSchema(schemaId);
        
        // Verify results
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ApiResponseDto responseBody = response.getBody();
        assertNotNull(responseBody);
        assertEquals("Schema not found or could not be removed", responseBody.getMessage());
        assertFalse(responseBody.isSuccess());
        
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
        ResponseEntity<List<SchemaDto>> response = schemaController.getStatus();
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(2, response.getBody().size());
        
        // Verify IDs match those in the test data
        List<String> responseIds = response.getBody().stream().map(SchemaDto::getId).collect(Collectors.toList());
        List<String> expectedIds = schemas.stream().map(SchemaConfig::getId).collect(Collectors.toList());
        assertTrue(responseIds.containsAll(expectedIds));
        
        // Verify interactions
        verify(schemaManager).getAllSchemaConfigs();
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testGetConfig() {
        // Call method under test
        ResponseEntity<Map<String, Object>> response = schemaController.getConfig();
        
        // Verify results
        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> responseBody = response.getBody();
        assertNotNull(responseBody);
        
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
