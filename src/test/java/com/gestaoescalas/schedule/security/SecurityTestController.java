package com.gestaoescalas.schedule.security;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SecurityTestController {

    @GetMapping("/security/test")
    public ResponseEntity<String> protectedEndpoint() {
        return ResponseEntity.ok("Access granted");
    }

    @PostMapping("/security/test")
    public ResponseEntity<String> postEndpoint() {
        return ResponseEntity.ok("Operation completed");
    }

    @GetMapping("/actuator/health/test")
    public ResponseEntity<String> healthEndpoint() {
        return ResponseEntity.ok("UP");
    }
}