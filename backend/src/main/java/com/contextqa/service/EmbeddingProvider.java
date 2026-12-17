package com.contextqa.service;

import java.util.List;

public interface EmbeddingProvider {
    String modelName();
    int tokenCount(String text);
    int maxTokens();
    List<float[]> embed(List<String> texts);
}
