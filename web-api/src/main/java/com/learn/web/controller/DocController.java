package com.learn.web.controller;

import com.learn.web.service.DocService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/docs")
public class DocController {
    private final DocService docService;

    public DocController(DocService docService) {
        this.docService = docService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, String>> getDoc(@PathVariable String id) {
        String content = docService.getDoc(id);
        if (content == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of("content", content, "format", "markdown"));
    }
}
