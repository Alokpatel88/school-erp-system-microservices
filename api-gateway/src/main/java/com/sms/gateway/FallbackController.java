package com.sms.gateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/auth")
    public ResponseEntity<Map<String, Object>> authFallback() {
        return serviceUnavailable("Auth service is temporarily unavailable. Please try again in a moment.");
    }

    @GetMapping("/student")
    public ResponseEntity<Map<String, Object>> studentFallback() {
        return serviceUnavailable("Student service is temporarily unavailable. Please try again.");
    }

    @GetMapping("/fee")
    public ResponseEntity<Map<String, Object>> feeFallback() {
        return serviceUnavailable("Fee service is temporarily unavailable. Please try again.");
    }

    @GetMapping("/school")
    public ResponseEntity<Map<String, Object>> schoolFallback() {
        return serviceUnavailable("School service is temporarily unavailable. Please try again.");
    }

    @GetMapping("/default")
    public ResponseEntity<Map<String, Object>> defaultFallback() {
        return serviceUnavailable("Service temporarily unavailable. Please try again shortly.");
    }

    private ResponseEntity<Map<String, Object>> serviceUnavailable(String message) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "success",   false,
                "message",   message,
                "errorCode", "SERVICE_UNAVAILABLE"
        ));
    }
}
