package com.contextqa;

import com.contextqa.dto.SearchResult;
import com.contextqa.repository.SearchRepository.Link;
import com.contextqa.service.HybridRanking;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class HybridRankingTest {
    private final UUID doc = UUID.randomUUID(), section = UUID.randomUUID();

    private SearchResult hit(UUID document, UUID parent, int index) {
        return new SearchResult(document, "Book", "file", "Same title", parent,
                UUID.randomUUID(), index, "text " + parent + index, "model", .75);
    }

    @Test void rewardsNeighboursOnlyUnderSameParentAndRanksBeforeLimiting() {
        var a = hit(doc, UUID.randomUUID(), 0);
        var b = hit(doc, section, 1);
        var c = hit(doc, section, 2);
        var result = HybridRanking.compare("other", List.of(a,b,c), List.of(), 2);
        assertEquals(a, result.vector().getFirst().passage());
        assertEquals(a, result.hybrid().getFirst().passage());
        var best = result.hybrid().get(1);
        assertEquals(b, best.passage());
        assertEquals(2, best.signals().documentPeers());
        assertEquals(1, best.signals().neighbours());
        assertEquals(1, best.signals().sectionPeers());
        assertEquals(.95/62+.05/61, best.rrf(), 1e-12);
    }

    @Test void linksAreScopedAndTiesPreserveVectorOrder() {
        var a = hit(doc, section, 1);
        var b = hit(UUID.randomUUID(), null, 2);
        var c = hit(UUID.randomUUID(), null, 3);
        var hits = List.of(a,b,c,a);
        var plain = HybridRanking.compare("other", hits, List.of(new Link(a.nodeId(), UUID.randomUUID(),1)), 10);
        assertEquals(3, plain.candidateCount());
        assertEquals(plain.vector(), plain.hybrid());
        assertTrue(plain.vector().stream().allMatch(r -> r.graphRank()==1 && r.graphScore()==0));
        var linked = HybridRanking.compare("other", hits, List.of(new Link(c.nodeId(), b.nodeId(), .8)), 10);
        assertEquals(1, linked.vector().get(1).graphRank());
        assertEquals(.4, linked.vector().get(1).graphScore(), 1e-9);
        assertTrue(HybridRanking.compare("other", List.of(),List.of(),10).hybrid().isEmpty());
    }

    private SearchResult passage(int index, String text) {
        return new SearchResult(doc, "Book", "file", "Section", section, UUID.randomUUID(),
                index, text, "model", .8);
    }

    @Test void rareTermsPromoteAPassageAndNoMatchesFallBackToVectors() {
        var a = passage(0, "A distant planet");
        var b = passage(3, "The planet Trantor");
        var hits = List.of(a,b);
        var ranked = HybridRanking.compare("TRANTOR planet", hits, List.of(), 1);
        assertEquals(a, ranked.vector().getFirst().passage());
        assertEquals(b, ranked.hybrid().getFirst().passage());
        assertEquals(.50, ranked.keywordWeight());
        var fallback = HybridRanking.compare("planet", hits, List.of(), 2);
        assertEquals(0, fallback.keywordWeight());
        assertEquals(fallback.vector(), fallback.hybrid());
    }

    @Test void overlappingWindowsAreDeferredWithoutDroppingSources() {
        var shared = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen";
        var a = passage(0, "start " + shared);
        var b = passage(1, shared + " end");
        var c = passage(4, "A different section of the story");
        var ranked = HybridRanking.compare("storytelling", List.of(a,b,c), List.of(), 3);
        assertEquals(List.of(a,c,b), ranked.hybrid().stream().map(HybridRanking.Ranked::passage).toList());
        assertTrue(ranked.hybrid().getLast().deferred());
        assertEquals(b, ranked.vector().get(1).passage());
    }
}
