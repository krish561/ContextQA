package com.contextqa.service;

import com.contextqa.entity.Document;
import com.contextqa.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;

    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    public Document createDocument(String title, String filename) {
        Document doc = new Document();
        doc.setTitle(title);
        doc.setFilename(filename);
        doc.setStatus("germinating");
        return documentRepository.save(doc);
    }

    public Document getDocumentById(UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }
}