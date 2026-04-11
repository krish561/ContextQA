package com.contextqa.service;

import com.contextqa.dto.DocumentDto;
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

    public List<DocumentDto> getAllDocuments() {
        return documentRepository.findAll()
                .stream()
                .map(this::toDto)
                .toList();
    }

    public DocumentDto createDocument(Document document) {
        Document saved = documentRepository.save(document);
        return toDto(saved);
    }

    public DocumentDto getDocumentById(String id) {
        Document document = documentRepository.findById(UUID.fromString(id))
                .orElseThrow(() -> new RuntimeException("Document not found: " + id));
        return toDto(document);
    }

    private DocumentDto toDto(Document d) {
        return new DocumentDto(
                d.getId(),
                d.getTitle(),
                d.getFilename(),
                d.getUploadedAt(),
                d.getMetadata(),
                d.getStatus()
        );
    }
}