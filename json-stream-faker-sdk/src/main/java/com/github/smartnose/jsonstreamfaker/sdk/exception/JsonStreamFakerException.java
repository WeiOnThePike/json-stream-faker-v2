package com.github.smartnose.jsonstreamfaker.sdk.exception;

/**
 * Base exception for all JSON Stream Faker SDK operations
 */
public class JsonStreamFakerException extends Exception {
    
    private final int statusCode;

    public JsonStreamFakerException(String message) {
        super(message);
        this.statusCode = 0;
    }

    public JsonStreamFakerException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
    }

    public JsonStreamFakerException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public JsonStreamFakerException(String message, int statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public boolean hasStatusCode() {
        return statusCode > 0;
    }
}
