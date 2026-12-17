package com.contextqa.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MiniLmEmbeddingProvider implements EmbeddingProvider {
    private final AllMiniLmL6V2EmbeddingModel model = new AllMiniLmL6V2EmbeddingModel();

    @Override
    public String modelName() {
        return "all-MiniLM-L6-v2";
    }

    @Override
    public int maxTokens() {
        return 125; // Stay below the 128-token cutoff including CLS and SEP to detect truncation.
    }

    @Override
    public int tokenCount(String text) {
        return model.estimateTokenCount(text) - 2;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        var segments = texts.stream().map(TextSegment::from).toList();
        return model.embedAll(segments).content().stream().map(Embedding::vector).toList();
    }
}
