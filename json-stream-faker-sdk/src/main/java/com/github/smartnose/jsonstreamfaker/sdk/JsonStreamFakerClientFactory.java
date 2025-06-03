package com.github.smartnose.jsonstreamfaker.sdk;

/**
 * Factory class for creating JsonStreamFakerClient instances with common configurations
 */
public class JsonStreamFakerClientFactory {

    /**
     * Create a client with default configuration for localhost
     */
    public static JsonStreamFakerClient createDefault() {
        JsonStreamFakerConfig config = JsonStreamFakerConfig.builder()
                .baseUrl("http://localhost:8080")
                .build();
        return new JsonStreamFakerClient(config);
    }

    /**
     * Create a client for a specific base URL
     */
    public static JsonStreamFakerClient create(String baseUrl) {
        JsonStreamFakerConfig config = JsonStreamFakerConfig.builder()
                .baseUrl(baseUrl)
                .build();
        return new JsonStreamFakerClient(config);
    }

    /**
     * Create a client with custom configuration
     */
    public static JsonStreamFakerClient create(JsonStreamFakerConfig config) {
        return new JsonStreamFakerClient(config);
    }

    /**
     * Create a client with API key authentication
     */
    public static JsonStreamFakerClient createWithApiKey(String baseUrl, String apiKey) {
        JsonStreamFakerConfig config = JsonStreamFakerConfig.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .build();
        return new JsonStreamFakerClient(config);
    }
}
