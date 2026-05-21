package com.learn.web.controller;

import com.learn.web.service.SessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping
    public List<Map<String, String>> listSessions() {
        return sessionService.getAllSessions();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getSession(@PathVariable String id) {
        try {
            Map<String, String> session = sessionService.getSession(id);
            if (session == null) return ResponseEntity.notFound().build();
            Map<String, String> result = new java.util.LinkedHashMap<>(session);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getClass().getName() + ": " + e.getMessage()));
        }
    }

    @GetMapping("/{id}/source")
    public ResponseEntity<?> getSource(@PathVariable String id) {
        try {
            String source = sessionService.getSessionSource(id);
            if (source == null) return ResponseEntity.notFound().build();
            Map<String, String> result = new java.util.LinkedHashMap<>();
            result.put("source", source);
            result.put("language", "java");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getClass().getName() + ": " + e.getMessage()));
        }
    }
}
