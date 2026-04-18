package com.sms.common.exception;

import org.springframework.http.HttpStatus;

// ─── Base Exception ───────────────────────────────────────────────────────────
public class SmsException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    public SmsException(String message, String errorCode, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public String getErrorCode() { return errorCode; }
    public HttpStatus getStatus() { return status; }
}
