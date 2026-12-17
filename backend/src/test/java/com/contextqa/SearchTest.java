package com.contextqa;

import com.contextqa.controller.SearchController;
import com.contextqa.dto.SearchResult;
import com.contextqa.repository.SearchRepository;
import com.contextqa.service.MiniLmEmbeddingProvider;
import com.contextqa.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SearchTest {
    private static final MiniLmEmbeddingProvider model = new MiniLmEmbeddingProvider();
    private final SearchRepository repository = mock(SearchRepository.class);
    private final MockMvc api = MockMvcBuilders.standaloneSetup(
            new SearchController(new SearchService(model, repository))).build();

    @Test
    void returnsSourceAndScoreForScopedQuery() throws Exception {
        UUID id = UUID.randomUUID();
        var hit = new SearchResult(id, "Animals", "animals.pdf", "Cats", UUID.randomUUID(), UUID.randomUUID(),
                0, "Kittens sleep.", model.modelName(), 0.91);
        when(repository.nearest(argThat(v -> v.length == 384), eq(model.modelName()), eq(id), eq(5)))
                .thenReturn(List.of(hit));
        api.perform(post("/api/search").contentType("application/json").content("""
                {"query":"Where do kittens sleep?","documentId":"%s","topK":5}
                """.formatted(id))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].section").value("Cats"))
                .andExpect(jsonPath("$[0].similarity").value(0.91));
    }

    @Test
    void defaultsToFiftyAcrossAllDocuments() throws Exception {
        api.perform(post("/api/search").contentType("application/json").content("""
                {"query":"cats"}
                """)).andExpect(status().isOk()).andExpect(content().json("[]"));
        verify(repository).nearest(any(), eq(model.modelName()), isNull(), eq(50));
    }

    @Test
    void rejectsInvalidRequestsBeforeSearching() throws Exception {
        for (String body : List.of("{}", "{\"query\":\" \"}", "{\"query\":\"cats\",\"topK\":0}",
                "{\"query\":\"cats\",\"topK\":51}", "{\"query\":\"" + "cats ".repeat(200) + "\"}")) {
            api.perform(post("/api/search").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void keywordCandidatesSupplementOnlyHybridAndDuplicatesCountOnce() throws Exception {
        UUID id = UUID.randomUUID();
        UUID section = UUID.randomUUID();
        var a = new SearchResult(id, "Book", "b.pdf", "Intro", section, UUID.randomUUID(),
                0, "The planet", model.modelName(), .80);
        var b = new SearchResult(id, "Book", "b.pdf", "Intro", section, UUID.randomUUID(),
                3, "The planet Trantor", model.modelName(), .78);
        when(repository.nearest(any(), eq(model.modelName()), eq(id), eq(50))).thenReturn(List.of(a));
        when(repository.keywords(any(), eq(model.modelName()), eq(id), eq("Trantor"))).thenReturn(List.of(a,b));
        api.perform(post("/api/search/compare").contentType("application/json").content("""
                {"query":"Trantor","documentId":"%s"}
                """.formatted(id))).andExpect(status().isOk())
                .andExpect(jsonPath("$.candidateCount").value(2))
                .andExpect(jsonPath("$.vector.length()").value(1))
                .andExpect(jsonPath("$.vector[0].passage.content").value("The planet"))
                .andExpect(jsonPath("$.hybrid[0].passage.content").value("The planet Trantor"));
    }
}
