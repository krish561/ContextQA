package com.contextqa.service;

import com.contextqa.dto.SearchResult;
import com.contextqa.repository.SearchRepository.Link;

import java.util.*;

public final class HybridRanking {
    private HybridRanking() {}
    private static final int RRF_K = 60;

    public record Signals(int documentPeers, int sectionPeers, int neighbours, double edgeWeight, List<String> entities) {
        // Saturate counts so long documents cannot dominate solely by size.
        public double score() {
            return .2 * Math.min(documentPeers, 3) / 3
                    + .3 * Math.min(sectionPeers, 3) / 3
                    + .2 * Math.min(neighbours, 2) / 2
                    + .5 * Math.min(edgeWeight, 1)
                    + .3 * Math.min(entities.size(), 3);
        }
    }

    public record Ranked(SearchResult passage, int vectorRank, int graphRank,
                         double graphScore, double rrf, Signals signals,
                         int keywordRank, double keywordScore, boolean deferred) {
        Ranked defer() {
            return new Ranked(passage, vectorRank, graphRank, graphScore, rrf, signals, keywordRank, keywordScore, true);
        }
    }
    public record Comparison(int candidateCount, int vectorCount, double keywordWeight, List<Ranked> vector, List<Ranked> hybrid) {}

    public static Comparison compare(String query, List<SearchResult> candidates, List<Link> links, int limit) {
        return compare(query, candidates, links, limit, candidates.size(), Map.of());
    }

    static Comparison compare(String query, List<SearchResult> candidates, List<Link> links, int limit, int baselineSize,
                              Map<UUID, List<String>> evidence) {
        int vectorCount = (int) candidates.stream().limit(baselineSize).map(SearchResult::nodeId).distinct().count();
        Map<UUID, SearchResult> unique = new LinkedHashMap<>();
        for (var hit : candidates) unique.putIfAbsent(hit.nodeId(), hit);
        var hits = List.copyOf(unique.values());
        // Directed links are evidence of relatedness in either direction.
        Map<UUID, Double> weights = new HashMap<>();
        for (Link link : links) {
            if (!unique.containsKey(link.source()) || !unique.containsKey(link.target())
                    || !Double.isFinite(link.weight()) || link.weight() <= 0 || link.source().equals(link.target())) continue;
            weights.merge(link.source(), link.weight(), Math::max);
            weights.merge(link.target(), link.weight(), Math::max);
        }
        List<Signals> signals = new ArrayList<>();
        for (var hit : hits) {
            int documents = 0, sections = 0, neighbours = 0;
            for (var peer : hits) {
                if (hit == peer || !hit.documentId().equals(peer.documentId())) continue;
                documents++;
                if (hit.sectionId() == null || !hit.sectionId().equals(peer.sectionId())) continue;
                sections++;
                if (hit.chunkIndex() != null && peer.chunkIndex() != null
                        && Math.abs((long) hit.chunkIndex() - peer.chunkIndex()) == 1) neighbours++;
            }
            signals.add(new Signals(documents, sections, neighbours, weights.getOrDefault(hit.nodeId(), 0d),
                    evidence.getOrDefault(hit.nodeId(), List.of())));
        }
        var terms = hits.stream().map(h -> new PassageTerms(h.content())).toList();
        double[] keyword = PassageTerms.relevance(query, terms);
        // With no discriminating words, give the keyword share back to semantic similarity.
        double keywordWeight = Arrays.stream(keyword).anyMatch(score -> score > 0) ? .50 : 0;
        List<Ranked> vector = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            var signal = signals.get(i);
            // Equal graph evidence gets the same rank, including the no-evidence case.
            int graphRank = 1;
            for (var other : signals) if (other.score() > signal.score() + 1e-10) graphRank++;
            int vectorRank = i + 1;
            int keywordRank = 1;
            for (double score : keyword) if (score > keyword[i] + 1e-10) keywordRank++;
            double rrf = (.95 - keywordWeight) / (RRF_K + vectorRank)
                    + keywordWeight / (RRF_K + keywordRank) + .05 / (RRF_K + graphRank);
            vector.add(new Ranked(hits.get(i), vectorRank, graphRank, signal.score(), rrf, signal,
                    keywordRank, keyword[i], false));
        }
        var ordered = vector.stream().sorted(Comparator.comparingDouble(Ranked::rrf).reversed()
                .thenComparingInt(Ranked::vectorRank)).toList();
        // Prefer fresh passages without burying an overlapping but highly relevant answer.
        // Each repeated window can be passed by at most two later results.
        List<Ranked> distinct = new ArrayList<>(), deferred = new ArrayList<>();
        for (var hit : ordered) {
            var text = terms.get(hit.vectorRank() - 1);
            boolean repeated = distinct.stream().anyMatch(prior ->
                    hit.passage().documentId().equals(prior.passage().documentId())
                    && text.overlaps(terms.get(prior.vectorRank() - 1)));
            if (repeated) deferred.add(hit.defer());
            else distinct.add(hit);
        }
        Map<UUID, Integer> positions = new HashMap<>();
        for (int i = 0; i < ordered.size(); i++) positions.put(ordered.get(i).passage().nodeId(), i);
        distinct.addAll(deferred);
        distinct.sort(Comparator.comparingInt(hit ->
                positions.get(hit.passage().nodeId()) + (hit.deferred() ? 2 : 0)));
        return new Comparison(hits.size(), vectorCount, keywordWeight, vector.stream().limit(Math.min(limit, vectorCount)).toList(),
                distinct.stream().limit(limit).toList());
    }
}
