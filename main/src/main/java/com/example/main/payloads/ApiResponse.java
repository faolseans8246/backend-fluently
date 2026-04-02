package com.example.main.payloads;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse {

    private String message;
    private boolean success = false;
    private Object data;

    public ApiResponse(String message) {
        this.message = message;
        this.success = true;
    }

    public ApiResponse(String message, boolean success) {
        this.message = message;
        this.success = success;
    }

    public ApiResponse(String message, Object data) {
        this.message = message;
        this.data = data;
        this.success = true;
    }

    public ApiResponse(Object data) {
        this.data = data;
        this.success = true;
        this.message = "successfully";
    }

    public static ApiResponse success(String message, Object data) {
        return new ApiResponse(message, true, data);
    }

    public static ApiResponse success(String message) {
        return new ApiResponse(message, true);
    }

    public static ApiResponse error(String message) {
        return new ApiResponse(message, false, null);
    }
}

