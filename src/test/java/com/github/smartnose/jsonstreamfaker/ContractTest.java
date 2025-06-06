package com.github.smartnose.jsonstreamfaker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.smartnose.jsonstreamfaker.dto.CreateSchemaDto;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests to ensure server API matches SDK expectations
 * These tests help prevent server/client contract mismatches
 * Uses Testcontainers to provide a real Kafka instance for testing
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public class ContractTest {

    @Container
    static final KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.4.0"));

    @DynamicPropertySource
    static void configureKafka(DynamicPropertyRegistry registry) {
        registry.add("json-stream-faker.kafka.default-bootstrap-servers", kafka::getBootstrapServers);
    }

    @LocalServerPort
    private int port;

    private final TestRestTemplate restTemplate = new TestRestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void testAddSchemaContract_ServerResponseMatchesSDKExpectation() throws Exception {
        // This test verifies that the server's POST /api/schemas response
        // can be deserialized into the expected SDK model structure
        
        String baseUrl = "http://localhost:" + port + "/api/schemas";
        
        // Create a request using server DTO (what server expects)
        CreateSchemaDto serverRequest = new CreateSchemaDto();
        serverRequest.setSchemaContent("{\"type\": \"object\", \"properties\": {\"name\": {\"type\": \"string\"}}}");
        serverRequest.setSchemaName("Contract Test Schema");
        serverRequest.setKafkaTopic("contract-test-topic");
        serverRequest.setBatchSize(10);
        serverRequest.setIntervalMs(1000);
        serverRequest.setAutoStart(false);
        
        // Send request to server
        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl, serverRequest, String.class);
        
        // Verify server responds with 201 CREATED
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        
        // Parse the JSON response to verify structure matches SDK expectations
        JsonNode responseJson = objectMapper.readTree(response.getBody());
        
        // Verify all expected fields are present (matching SDK's SchemaDetail model)
        assertTrue(responseJson.has("id"), "Response should have 'id' field");
        assertTrue(responseJson.has("schemaName"), "Response should have 'schemaName' field");
        assertTrue(responseJson.has("kafkaTopic"), "Response should have 'kafkaTopic' field");
        assertTrue(responseJson.has("schemaContent"), "Response should have 'schemaContent' field");
        assertTrue(responseJson.has("active"), "Response should have 'active' field");
        assertTrue(responseJson.has("paused"), "Response should have 'paused' field");
        assertTrue(responseJson.has("messageCount"), "Response should have 'messageCount' field");
        assertTrue(responseJson.has("batchSize"), "Response should have 'batchSize' field");
        assertTrue(responseJson.has("intervalMs"), "Response should have 'intervalMs' field");
        assertTrue(responseJson.has("addGenerationTimestamp"), "Response should have 'addGenerationTimestamp' field");
        
        // Verify field values match the request
        assertEquals(serverRequest.getSchemaName(), responseJson.get("schemaName").asText());
        assertEquals(serverRequest.getKafkaTopic(), responseJson.get("kafkaTopic").asText());
        assertEquals(serverRequest.getSchemaContent(), responseJson.get("schemaContent").asText());
        assertEquals(serverRequest.getBatchSize(), responseJson.get("batchSize").asInt());
        assertEquals(serverRequest.getIntervalMs(), responseJson.get("intervalMs").asInt());
        
        // Verify default values
        assertFalse(responseJson.get("active").asBoolean(), "New schema should not be active by default");
        assertFalse(responseJson.get("paused").asBoolean(), "New schema should not be paused by default");
        assertEquals(0L, responseJson.get("messageCount").asLong(), "Message count should be 0 for new schema");
        
        System.out.println("✓ Contract test passed: Server response contains all expected fields for SDK compatibility");
        System.out.println("✓ Using Kafka container: " + kafka.getBootstrapServers());
    }

    @Test
    public void testCreateSchemaRequest_SDKCompatibleRequestStructure() throws Exception {
        // This test verifies that a request with SDK-like structure 
        // can be processed by the server successfully
        
        String baseUrl = "http://localhost:" + port + "/api/schemas";
        
        // Create a request that mimics SDK's CreateSchemaRequest structure
        Map<String, Object> sdkLikeRequest = new HashMap<>();
        sdkLikeRequest.put("schemaContent", "{\"type\": \"object\", \"properties\": {\"age\": {\"type\": \"number\"}}}");
        sdkLikeRequest.put("schemaName", "SDK Contract Test Schema");
        sdkLikeRequest.put("kafkaTopic", "sdk-contract-test-topic");
        sdkLikeRequest.put("batchSize", 20);
        sdkLikeRequest.put("intervalMs", 2000);
        sdkLikeRequest.put("autoStart", false);
        sdkLikeRequest.put("addGenerationTimestamp", true);
        sdkLikeRequest.put("timestampFieldName", "created_at");
        
        // Send JSON request to server  
        ResponseEntity<String> response = restTemplate.postForEntity(baseUrl, sdkLikeRequest, String.class);
        
        // Verify server accepts the request and responds successfully
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        
        // Verify server can process the request and create the schema
        JsonNode createdSchema = objectMapper.readTree(response.getBody());
        assertEquals(sdkLikeRequest.get("schemaName"), createdSchema.get("schemaName").asText());
        assertEquals(sdkLikeRequest.get("kafkaTopic"), createdSchema.get("kafkaTopic").asText());
        assertEquals(sdkLikeRequest.get("schemaContent"), createdSchema.get("schemaContent").asText());
        assertEquals(sdkLikeRequest.get("batchSize"), createdSchema.get("batchSize").asInt());
        assertEquals(sdkLikeRequest.get("intervalMs"), createdSchema.get("intervalMs").asInt());
        assertEquals(sdkLikeRequest.get("addGenerationTimestamp"), createdSchema.get("addGenerationTimestamp").asBoolean());
        assertEquals(sdkLikeRequest.get("timestampFieldName"), createdSchema.get("timestampFieldName").asText());
        
        System.out.println("✓ Contract test passed: SDK-compatible request successfully processed by server");
        System.out.println("✓ Using Kafka container: " + kafka.getBootstrapServers());
    }

    @Test 
    public void testFieldMappingConsistency() throws Exception {
        // This test ensures field names and types are consistent between server DTOs and expected SDK models
        
        // Create instances of server DTOs
        CreateSchemaDto serverDto = new CreateSchemaDto();
        
        // Test that the DTO can be serialized to JSON with expected field names
        String testContent = "{\"test\": \"value\"}";
        String testName = "Test Schema";
        String testTopic = "test-topic";
        
        serverDto.setSchemaContent(testContent);
        serverDto.setSchemaName(testName);
        serverDto.setKafkaTopic(testTopic);
        serverDto.setBatchSize(100);
        serverDto.setIntervalMs(5000);
        serverDto.setAutoStart(true);
        serverDto.setAddGenerationTimestamp(true);
        serverDto.setTimestampFieldName("timestamp");
        
        // Serialize to JSON
        String serverJson = objectMapper.writeValueAsString(serverDto);
        JsonNode jsonNode = objectMapper.readTree(serverJson);
        
        // Verify expected field names are present (matching what SDK expects)
        assertTrue(jsonNode.has("schemaContent"), "Should have schemaContent field");
        assertTrue(jsonNode.has("schemaName"), "Should have schemaName field");
        assertTrue(jsonNode.has("kafkaTopic"), "Should have kafkaTopic field");
        assertTrue(jsonNode.has("batchSize"), "Should have batchSize field");
        assertTrue(jsonNode.has("intervalMs"), "Should have intervalMs field");
        assertTrue(jsonNode.has("autoStart"), "Should have autoStart field");
        assertTrue(jsonNode.has("addGenerationTimestamp"), "Should have addGenerationTimestamp field");
        assertTrue(jsonNode.has("timestampFieldName"), "Should have timestampFieldName field");
        
        // Verify values
        assertEquals(testName, jsonNode.get("schemaName").asText());
        assertEquals(testTopic, jsonNode.get("kafkaTopic").asText());
        assertEquals(testContent, jsonNode.get("schemaContent").asText());
        
        System.out.println("✓ Field mapping consistency test passed");
        System.out.println("✓ Using Kafka container: " + kafka.getBootstrapServers());
    }
}
