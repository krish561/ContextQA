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
import java.util.UUID;
import java.io.BufferedInputStream;
import com.contextqa.dto.NodeDto;
import com.contextqa.service.NodeService;
import com.contextqa.service.IngestionRunService;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final IngestionPipelineService ingestionPipelineService;

    private final NodeService nodes;
    private final IngestionRunService runs;

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/hierarchy")
    public List<NodeDto> hierarchy(@PathVariable UUID id) {
        return nodes.hierarchy(id);
    }

    @GetMapping("/{id}/ingestion-runs")
    public List<IngestionRunDto> history(@PathVariable UUID id) {
        return runs.history(id);
    }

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

    @PostMapping("/upload")
    public ResponseEntity<IngestionRunDto> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title) throws IOException {

        try (var input = new BufferedInputStream(file.getInputStream())) {
            input.mark(8);
            if (!java.util.Arrays.equals(input.readNBytes(5), new byte[]{'%', 'P', 'D', 'F', '-'})) {
                throw new IllegalArgumentException("Choose a valid PDF file");
            }
            input.reset();
            Document document = new Document();
            document.setTitle(title);
            document.setFilename(file.getOriginalFilename());
            DocumentDto created = documentService.createDocument(document);
            var run = ingestionPipelineService.ingest(created.id().toString(), input);
            return ResponseEntity.status(201).body(run);
        }
    }
}
