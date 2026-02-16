package com.contextqa.controller;

import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public Map<String, String> healthCheck() {
        return Map.of(
                "status", "healthy",
                "message", "ContextQA backend is running!",
                "database", "connected"
        );
    }
}