package com.sms.student.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Local ApiResponse for student-service.
 * Constructor is public so GlobalExceptionHandler can build typed responses (e.g. Map<String,String>).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    private final boolean success;
    private final String message;
    private final T data;
    private final String errorCode;
    private final LocalDateTime timestamp;

    public ApiResponse(boolean success, String message, T data, String errorCode) {
        this.success   = success;
        this.message   = message;
        this.data      = data;
        this.errorCode = errorCode;
        this.timestamp = LocalDateTime.now();
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "Success", data, null);
    }

    public static <T> ApiResponse<T> success(String msg, T data) {
        return new ApiResponse<>(true, msg, data, null);
    }

    public static <T> ApiResponse<T> error(String msg, String code) {
        return new ApiResponse<>(false, msg, null, code);
    }

    public boolean isSuccess()          { return success; }
    public String getMessage()          { return message; }
    public T getData()                  { return data; }
    public String getErrorCode()        { return errorCode; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
