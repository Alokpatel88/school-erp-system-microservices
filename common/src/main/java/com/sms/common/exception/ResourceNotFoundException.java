package com.sms.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends SmsException {

    public ResourceNotFoundException(String message) {
        super(message, "NOT_FOUND", HttpStatus.NOT_FOUND);
    }

    public ResourceNotFoundException(String resource, String field, Object value) {
        super(resource + " not found with " + field + ": " + value, "NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}
