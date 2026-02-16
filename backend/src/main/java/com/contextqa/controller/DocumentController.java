package com.contextqa.controller;

import com.contextqa.entity.Document;
import com.contextqa.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping
    public List<Document> getAllDocuments() {
        return documentService.getAllDocuments();
    }

    @PostMapping
    public Document createDocument(@RequestBody Map<String, String> request) {
        String title = request.get("title");
        String filename = request.get("filename");
        return documentService.createDocument(title, filename);
    }

    @GetMapping("/{id}")
    public Document getDocument(@PathVariable UUID id) {
        return documentService.getDocumentById(id);
    }
}