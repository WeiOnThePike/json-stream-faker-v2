package com.github.smartnose.jsonstreamfaker.sdk;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.smartnose.jsonstreamfaker.sdk.exception.ApiClientException;
import com.github.smartnose.jsonstreamfaker.sdk.exception.ApiServerException;
import com.github.smartnose.jsonstreamfaker.sdk.exception.JsonStreamFakerException;
import com.github.smartnose.jsonstreamfaker.sdk.model.ApiResponse;
import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.Schema;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Main client for interacting with the JSON Stream Faker API
 */
public class JsonStreamFakerClient {
    
    private static final Logger logger = LoggerFactory.getLogger(JsonStreamFakerClient.class);
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");
    
    private final JsonStreamFakerConfig config;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public JsonStreamFakerClient(JsonStreamFakerConfig config) {
        this.config = config;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(config.getConnectTimeoutMs(), TimeUnit.MILLISECONDS)
                .readTimeout(config.getReadTimeoutMs(), TimeUnit.MILLISECONDS)
                .writeTimeout(config.getWriteTimeoutMs(), TimeUnit.MILLISECONDS)
                .build();
    }

    /**
     * Get all schemas
     */
    public List<Schema> getAllSchemas() throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas";
        Request request = buildGetRequest(url);
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, new TypeReference<List<Schema>>() {});
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to get schemas", e);
        }
    }

    /**
     * Get schema by ID
     */
    public SchemaDetail getSchema(String id) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/" + id;
        Request request = buildGetRequest(url);
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, SchemaDetail.class);
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to get schema: " + id, e);
        }
    }

    /**
     * Create a new schema
     */
    public SchemaDetail createSchema(CreateSchemaRequest request) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas";
        
        try {
            String jsonBody = objectMapper.writeValueAsString(request);
            Request httpRequest = buildPostRequest(url, jsonBody);
            
            try (Response response = httpClient.newCall(httpRequest).execute()) {
                String responseBody = getResponseBodyString(response);
                
                if (!response.isSuccessful()) {
                    handleErrorResponse(response, responseBody);
                }
                
                return objectMapper.readValue(responseBody, SchemaDetail.class);
            }
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to create schema", e);
        }
    }

    /**
     * Delete schema by ID
     */
    public ApiResponse deleteSchema(String id) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/" + id;
        Request request = buildDeleteRequest(url);
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, ApiResponse.class);
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to delete schema: " + id, e);
        }
    }

    /**
     * Start schema generator
     */
    public ApiResponse startSchema(String id) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/" + id + "/start";
        Request request = buildPostRequest(url, "");
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, ApiResponse.class);
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to start schema: " + id, e);
        }
    }

    /**
     * Pause schema generator
     */
    public ApiResponse pauseSchema(String id) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/" + id + "/pause";
        Request request = buildPostRequest(url, "");
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, ApiResponse.class);
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to pause schema: " + id, e);
        }
    }

    /**
     * Stop schema generator
     */
    public ApiResponse stopSchema(String id) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/" + id + "/stop";
        Request request = buildPostRequest(url, "");
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, ApiResponse.class);
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to stop schema: " + id, e);
        }
    }

    /**
     * Get configuration
     */
    public Map<String, Object> getConfig() throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/config";
        Request request = buildGetRequest(url);
        
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = getResponseBodyString(response);
            
            if (!response.isSuccessful()) {
                handleErrorResponse(response, responseBody);
            }
            
            return objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {});
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to get configuration", e);
        }
    }

    /**
     * Update Kafka properties
     */
    public ApiResponse updateKafkaProperties(Map<String, String> properties) throws JsonStreamFakerException {
        String url = config.getBaseUrl() + "/api/schemas/kafka-properties";
        
        try {
            String jsonBody = objectMapper.writeValueAsString(properties);
            Request request = buildPostRequest(url, jsonBody);
            
            try (Response response = httpClient.newCall(request).execute()) {
                String responseBody = getResponseBodyString(response);
                
                if (!response.isSuccessful()) {
                    handleErrorResponse(response, responseBody);
                }
                
                return objectMapper.readValue(responseBody, ApiResponse.class);
            }
        } catch (IOException e) {
            throw new JsonStreamFakerException("Failed to update Kafka properties", e);
        }
    }

    // Private helper methods
    
    private Request buildGetRequest(String url) {
        Request.Builder builder = new Request.Builder()
                .url(url)
                .get();
        
        addAuthHeader(builder);
        return builder.build();
    }

    private Request buildPostRequest(String url, String jsonBody) {
        RequestBody body = RequestBody.create(jsonBody, JSON_MEDIA_TYPE);
        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(body);
        
        addAuthHeader(builder);
        return builder.build();
    }

    private Request buildDeleteRequest(String url) {
        Request.Builder builder = new Request.Builder()
                .url(url)
                .delete();
        
        addAuthHeader(builder);
        return builder.build();
    }

    private void addAuthHeader(Request.Builder builder) {
        if (config.getApiKey() != null && !config.getApiKey().trim().isEmpty()) {
            builder.addHeader(config.getApiKeyHeader(), config.getApiKey());
        }
    }

    private String getResponseBodyString(Response response) throws IOException {
        ResponseBody body = response.body();
        return body != null ? body.string() : "";
    }

    private void handleErrorResponse(Response response, String responseBody) throws JsonStreamFakerException {
        int statusCode = response.code();
        String message = "HTTP " + statusCode + ": " + response.message();
        
        // Try to extract error message from response body
        if (responseBody != null && !responseBody.trim().isEmpty()) {
            try {
                ApiResponse apiResponse = objectMapper.readValue(responseBody, ApiResponse.class);
                if (apiResponse.getMessage() != null && !apiResponse.getMessage().trim().isEmpty()) {
                    message = apiResponse.getMessage();
                }
            } catch (Exception e) {
                // If we can't parse the error response, use the raw body
                message = responseBody;
            }
        }
        
        if (statusCode >= 400 && statusCode < 500) {
            throw new ApiClientException(message, statusCode);
        } else if (statusCode >= 500) {
            throw new ApiServerException(message, statusCode);
        } else {
            throw new JsonStreamFakerException(message, statusCode);
        }
    }

    /**
     * Close the client and release resources
     */
    public void close() {
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}
