package com.github.smartnose.jsonstreamfaker.sdk;

/**
 * Configuration for the JSON Stream Faker SDK client
 */
public class JsonStreamFakerConfig {
    
    private final String baseUrl;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;
    private final int writeTimeoutMs;
    private final String apiKeyHeader;
    private final String apiKey;

    private JsonStreamFakerConfig(Builder builder) {
        this.baseUrl = builder.baseUrl;
        this.connectTimeoutMs = builder.connectTimeoutMs;
        this.readTimeoutMs = builder.readTimeoutMs;
        this.writeTimeoutMs = builder.writeTimeoutMs;
        this.apiKeyHeader = builder.apiKeyHeader;
        this.apiKey = builder.apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public int getWriteTimeoutMs() {
        return writeTimeoutMs;
    }

    public String getApiKeyHeader() {
        return apiKeyHeader;
    }

    public String getApiKey() {
        return apiKey;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(String baseUrl) {
        return new Builder().baseUrl(baseUrl);
    }

    public static class Builder {
        private String baseUrl = "http://localhost:8080";
        private int connectTimeoutMs = 10000; // 10 seconds
        private int readTimeoutMs = 30000;    // 30 seconds
        private int writeTimeoutMs = 30000;   // 30 seconds
        private String apiKeyHeader = "X-API-Key";
        private String apiKey;

        private Builder() {
        }

        public Builder baseUrl(String baseUrl) {
            if (baseUrl == null || baseUrl.trim().isEmpty()) {
                throw new IllegalArgumentException("Base URL cannot be null or empty");
            }
            // Remove trailing slash if present
            this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
            return this;
        }

        public Builder connectTimeout(int timeoutMs) {
            if (timeoutMs < 0) {
                throw new IllegalArgumentException("Connect timeout must be non-negative");
            }
            this.connectTimeoutMs = timeoutMs;
            return this;
        }

        public Builder readTimeout(int timeoutMs) {
            if (timeoutMs < 0) {
                throw new IllegalArgumentException("Read timeout must be non-negative");
            }
            this.readTimeoutMs = timeoutMs;
            return this;
        }

        public Builder writeTimeout(int timeoutMs) {
            if (timeoutMs < 0) {
                throw new IllegalArgumentException("Write timeout must be non-negative");
            }
            this.writeTimeoutMs = timeoutMs;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder apiKeyHeader(String headerName) {
            this.apiKeyHeader = headerName;
            return this;
        }

        public JsonStreamFakerConfig build() {
            return new JsonStreamFakerConfig(this);
        }
    }
}
