package com.github.smartnose.jsonstreamfaker.sdk.exception;

/**
 * Exception thrown when an API request fails due to client error (4xx status codes)
 */
public class ApiClientException extends JsonStreamFakerException {

    public ApiClientException(String message, int statusCode) {
        super(message, statusCode);
    }

    public ApiClientException(String message, int statusCode, Throwable cause) {
        super(message, statusCode, cause);
    }
}
