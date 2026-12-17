package com.contextqa;

import com.contextqa.service.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LocalEmbeddingTest {
    private static final EmbeddingProvider provider = new MiniLmEmbeddingProvider();

    @Test
    void localVectorsRankRelatedTextFirst() {
        var vectors = provider.embed(List.of("Where do cats sleep?", "A kitten naps on a bed.",
                "PostgreSQL uses indexes to accelerate queries."));
        assertEquals(3, vectors.size());
        for (var vector : vectors) assertEquals(384, vector.length);
        assertTrue(dot(vectors.get(0), vectors.get(1)) > dot(vectors.get(0), vectors.get(2)));
    }

    private double dot(float[] a, float[] b) {
        double score = 0;
        for (int i = 0; i < a.length; i++) score += a[i] * b[i];
        return score;
    }

    @Test
    void oversizedSentenceRetainsTailAndFitsModel() {
        assertEquals(1, provider.tokenCount("water"));
        var parser = new DocumentParsingService(provider);
        var chunks = parser.chunkText("water ".repeat(700) + "final word.");
        assertTrue(chunks.size() >= 3);
        assertTrue(chunks.getLast().endsWith("final word."));
        for (var chunk : chunks) assertTrue(provider.tokenCount(chunk) <= provider.maxTokens());
    }
}
