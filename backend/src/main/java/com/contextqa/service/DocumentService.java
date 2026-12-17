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
    private final EntityIndex entityIndex;

    public List<DocumentDto> getAllDocuments() {
        return documentRepository.findAll()
                .stream()
                .map(this::toDto)
                .toList();
    }

    public DocumentDto createDocument(Document document) {
        if (document.getTitle() == null || document.getTitle().isBlank() || document.getTitle().length() > 255)
            throw new IllegalArgumentException("Title must contain 1 to 255 characters");
        document.setTitle(document.getTitle().strip());
        Document saved = documentRepository.save(document);
        return toDto(saved);
    }

    public DocumentDto getDocumentById(String id) {
        Document document = documentRepository.findById(UUID.fromString(id))
                .orElseThrow(() -> new java.util.NoSuchElementException("Document not found: " + id));
        return toDto(document);
    }

    @org.springframework.transaction.annotation.Transactional
    public void delete(UUID id) {
        // Database cascades remove descendant nodes, vectors, runs and links atomically.
        if (documentRepository.removeDocument(id) == 0) {
            throw new java.util.NoSuchElementException("Document not found");
        }
        entityIndex.clear(id);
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