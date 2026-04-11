package com.contextqa.controller;

import com.contextqa.dto.DocumentDto;
import com.contextqa.entity.Document;
import com.contextqa.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping
    public ResponseEntity<List<DocumentDto>> getAllDocuments() {
        return ResponseEntity.ok(documentService.getAllDocuments());
    }

    @PostMapping
    public ResponseEntity<DocumentDto> createDocument(@RequestBody CreateDocumentRequest request) {
        Document document = new Document();
        document.setTitle(request.title());
        document.setFilename(request.filename());

        DocumentDto created = documentService.createDocument(document);
        return ResponseEntity.status(201).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentDto> getDocument(@PathVariable String id) {
        DocumentDto document = documentService.getDocumentById(id);
        return ResponseEntity.ok(document);
    }

    public record CreateDocumentRequest(String title, String filename) {}
}