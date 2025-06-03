package com.github.smartnose.jsonstreamfaker.sdk.exception;

/**
 * Exception thrown when an API request fails due to server error (5xx status codes)
 */
public class ApiServerException extends JsonStreamFakerException {

    public ApiServerException(String message, int statusCode) {
        super(message, statusCode);
    }

    public ApiServerException(String message, int statusCode, Throwable cause) {
        super(message, statusCode, cause);
    }
}
