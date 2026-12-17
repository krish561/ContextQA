package com.contextqa.controller;

import com.contextqa.dto.SearchResult;
import com.contextqa.repository.ContextRepository;
import com.contextqa.service.ContextAssembler;
import com.contextqa.service.HybridRanking;
import com.contextqa.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ContextController {
    private final SearchService search;
    private final ContextRepository repository;
    private final ContextAssembler assembler;

    public record Request(String query, UUID documentId, Integer topK, Integer budget) {}

    @PostMapping("/api/search/context")
    public ContextAssembler.Context context(@RequestBody Request request) {
        int budget = request.budget() == null ? 2000 : request.budget();
        int limit = request.topK() == null ? 10 : request.topK();
        if (budget < 128 || budget > 8000) throw new IllegalArgumentException("Budget must be 128 to 8000 tokens");
        if (limit < 1 || limit > 10) throw new IllegalArgumentException("topK must be 1 to 10");
        var anchors = search.compare(request.query(), request.documentId(), limit).hybrid().stream()
                .map(HybridRanking.Ranked::passage).toList();
        return assembler.assemble(anchors.stream().map(SearchResult::nodeId).toList(),
                repository.windows(anchors), budget);
    }
}
