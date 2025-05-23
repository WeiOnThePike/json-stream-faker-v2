package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;

/**
 * DTO for API responses with a generic message
 */
public class ApiResponseDto implements Serializable {
    private String message;
    private boolean success;

    public ApiResponseDto() {
    }

    public ApiResponseDto(String message, boolean success) {
        this.message = message;
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }
}