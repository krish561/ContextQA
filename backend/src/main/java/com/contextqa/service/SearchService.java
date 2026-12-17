package com.contextqa.service;

import com.contextqa.dto.SearchResult;
import com.contextqa.repository.SearchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SearchService {
    private final EmbeddingProvider provider;
    private final SearchRepository repository;

    public HybridRanking.Comparison compare(String query, UUID documentId, Integer topK) {
        return compare(query, documentId, topK, true);
    }

    public HybridRanking.Comparison compare(String query, UUID documentId, Integer topK, boolean useEntities) {
        int limit = validateLimit(topK == null ? 10 : topK);
        var vector = encode(query);
        var baseline = repository.nearest(vector, provider.modelName(), documentId, 50);
        var extra = repository.keywords(vector, provider.modelName(), documentId, query);
        var matches = useEntities ? repository.resolve(EntityExtractor.phrases(query), documentId)
                : java.util.List.<SearchRepository.EntityMatch>of();
        var ids = matches.stream().map(SearchRepository.EntityMatch::id).toList();
        var hits = new java.util.ArrayList<>(baseline);
        extra.stream().sorted(java.util.Comparator.comparingDouble(SearchResult::similarity).reversed())
                .forEach(hits::add);
        if (!ids.isEmpty()) hits.addAll(repository.related(vector, provider.modelName(), documentId, ids));
        var chunks = hits.stream().map(SearchResult::nodeId).distinct().toList();
        var evidence = repository.evidence(ids, chunks).stream().collect(java.util.stream.Collectors.groupingBy(
                SearchRepository.Evidence::chunkId, java.util.stream.Collectors.mapping(
                        SearchRepository.Evidence::name, java.util.stream.Collectors.toList())));
        return HybridRanking.compare(query, hits, repository.links(chunks), limit, baseline.size(), evidence);
    }

    private int validateLimit(int limit) {
        if (limit < 1 || limit > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "topK must be between 1 and 50");
        }
        return limit;
    }

    public List<SearchResult> search(String query, UUID documentId, Integer topK) {
        int limit = validateLimit(topK == null ? 50 : topK);
        return repository.nearest(encode(query), provider.modelName(), documentId, limit);
    }

    private float[] encode(String query) {
        if (query == null || query.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A query is required");
        }
        String text = query.strip();
        if (provider.tokenCount(text) > provider.maxTokens()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query exceeds model token limit");
        }
        return provider.embed(List.of(text)).getFirst();
    }
}
