package com.contextqa.controller;

import com.contextqa.dto.SearchResult;
import com.contextqa.service.SearchService;
import com.contextqa.service.HybridRanking;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class SearchController {
    private final SearchService service;

    public record SearchRequest(String query, UUID documentId, Integer topK) {}

    @PostMapping("/api/search/compare")
    public HybridRanking.Comparison compare(@RequestBody SearchRequest request,
            @RequestParam(defaultValue = "true") boolean useEntities) {
        return service.compare(request.query(), request.documentId(), request.topK(), useEntities);
    }

    @PostMapping("/api/search")
    public List<SearchResult> search(@RequestBody SearchRequest request) {
        return service.search(request.query(), request.documentId(), request.topK());
    }
}
