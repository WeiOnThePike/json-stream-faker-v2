package com.github.smartnose.jsonstreamfaker.sdk;

import com.github.smartnose.jsonstreamfaker.sdk.exception.JsonStreamFakerException;
import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.Schema;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonStreamFakerClientTest {

    private MockWebServer mockWebServer;
    private JsonStreamFakerClient client;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        
        String baseUrl = String.format("http://localhost:%s", mockWebServer.getPort());
        JsonStreamFakerConfig config = JsonStreamFakerConfig.builder()
                .baseUrl(baseUrl)
                .build();
        
        client = new JsonStreamFakerClient(config);
    }

    @AfterEach
    void tearDown() throws IOException {
        client.close();
        mockWebServer.shutdown();
    }

    @Test
    void testGetAllSchemas() throws Exception {
        // Mock response
        String jsonResponse = "[{\"id\":\"1\",\"schemaName\":\"test-schema\",\"kafkaTopic\":\"test-topic\"," +
                "\"active\":true,\"paused\":false,\"messageCount\":100,\"batchSize\":10,\"intervalMs\":1000}]";
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(jsonResponse)
                .addHeader("Content-Type", "application/json"));

        // Test
        List<Schema> schemas = client.getAllSchemas();

        // Verify
        assertEquals(1, schemas.size());
        Schema schema = schemas.get(0);
        assertEquals("1", schema.getId());
        assertEquals("test-schema", schema.getSchemaName());
        assertEquals("test-topic", schema.getKafkaTopic());
        assertTrue(schema.isActive());
        assertFalse(schema.isPaused());
        assertEquals(100, schema.getMessageCount());
        assertEquals(10, schema.getBatchSize());
        assertEquals(1000, schema.getIntervalMs());

        // Verify request
        RecordedRequest request = mockWebServer.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/schemas", request.getPath());
    }

    @Test
    void testGetSchema() throws Exception {
        // Mock response
        String jsonResponse = "{\"id\":\"1\",\"schemaName\":\"test-schema\",\"kafkaTopic\":\"test-topic\"," +
                "\"active\":true,\"paused\":false,\"messageCount\":100,\"batchSize\":10,\"intervalMs\":1000," +
                "\"schemaContent\":\"{\\\"type\\\":\\\"object\\\"}\",\"addGenerationTimestamp\":true," +
                "\"timestampFieldName\":\"timestamp\"}";
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(jsonResponse)
                .addHeader("Content-Type", "application/json"));

        // Test
        SchemaDetail schema = client.getSchema("1");

        // Verify
        assertEquals("1", schema.getId());
        assertEquals("test-schema", schema.getSchemaName());
        assertEquals("{\"type\":\"object\"}", schema.getSchemaContent());
        assertTrue(schema.isAddGenerationTimestamp());
        assertEquals("timestamp", schema.getTimestampFieldName());

        // Verify request
        RecordedRequest request = mockWebServer.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/schemas/1", request.getPath());
    }

    @Test
    void testCreateSchema() throws Exception {
        // Mock response
        String jsonResponse = "{\"id\":\"1\",\"schemaName\":\"new-schema\",\"kafkaTopic\":\"new-topic\"," +
                "\"active\":false,\"paused\":false,\"messageCount\":0,\"batchSize\":5,\"intervalMs\":2000," +
                "\"schemaContent\":\"{\\\"type\\\":\\\"object\\\"}\",\"addGenerationTimestamp\":false," +
                "\"timestampFieldName\":null}";
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(jsonResponse)
                .addHeader("Content-Type", "application/json"));

        // Create request
        CreateSchemaRequest request = CreateSchemaRequest.builder()
                .schemaName("new-schema")
                .kafkaTopic("new-topic")
                .schemaContent("{\"type\":\"object\"}")
                .batchSize(5)
                .intervalMs(2000)
                .autoStart(false)
                .addGenerationTimestamp(false)
                .build();

        // Test
        SchemaDetail schema = client.createSchema(request);

        // Verify
        assertEquals("1", schema.getId());
        assertEquals("new-schema", schema.getSchemaName());
        assertEquals("new-topic", schema.getKafkaTopic());

        // Verify request
        RecordedRequest recordedRequest = mockWebServer.takeRequest();
        assertEquals("POST", recordedRequest.getMethod());
        assertEquals("/api/schemas", recordedRequest.getPath());
        assertTrue(recordedRequest.getBody().readUtf8().contains("new-schema"));
    }

    @Test
    void testStartSchema() throws Exception {
        // Mock response
        String jsonResponse = "{\"message\":\"Schema started successfully\",\"success\":true}";
        
        mockWebServer.enqueue(new MockResponse()
                .setBody(jsonResponse)
                .addHeader("Content-Type", "application/json"));

        // Test
        var response = client.startSchema("1");

        // Verify
        assertTrue(response.isSuccess());
        assertEquals("Schema started successfully", response.getMessage());

        // Verify request
        RecordedRequest request = mockWebServer.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/schemas/1/start", request.getPath());
    }

    @Test
    void testErrorHandling() {
        // Mock error response
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(404)
                .setBody("{\"message\":\"Schema not found\",\"success\":false}")
                .addHeader("Content-Type", "application/json"));

        // Test
        JsonStreamFakerException exception = assertThrows(JsonStreamFakerException.class, 
                () -> client.getSchema("nonexistent"));

        // Verify
        assertEquals("Schema not found", exception.getMessage());
        assertEquals(404, exception.getStatusCode());
    }
}
