package com.contextqa.controller;

import com.contextqa.dto.DocumentDto;
import com.contextqa.dto.IngestionRunDto;
import com.contextqa.entity.Document;
import com.contextqa.service.DocumentService;
import com.contextqa.service.IngestionPipelineService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final IngestionPipelineService ingestionPipelineService;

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
//    @PostMapping("/debug-xml")
//    public ResponseEntity<String> debugXml(@RequestParam("file") MultipartFile file) throws IOException {
//        String xml = ingestionPipelineService.getDocumentParsingService()
//                .extractXml(file.getInputStream());
//        return ResponseEntity.ok(xml);
//    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentDto> getDocument(@PathVariable String id) {
        DocumentDto document = documentService.getDocumentById(id);
        return ResponseEntity.ok(document);
    }

    public record CreateDocumentRequest(String title, String filename) {}

    @PostMapping("/upload")
    public ResponseEntity<IngestionRunDto> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title) throws IOException {

        // Create document record first
        Document document = new Document();
        document.setTitle(title);
        document.setFilename(file.getOriginalFilename());
        DocumentDto created = documentService.createDocument(document);

        // Run ingestion pipeline
        IngestionRunDto run = ingestionPipelineService.ingest(
                created.id().toString(),
                file.getInputStream()
        );

        return ResponseEntity.status(201).body(run);
    }
}