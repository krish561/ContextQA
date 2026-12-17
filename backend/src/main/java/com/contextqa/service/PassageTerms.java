package com.contextqa.service;

import java.util.*;
import java.util.regex.Pattern;

final class PassageTerms {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> STOP = Set.of(("what did could would who was were the of for at by where are "
            + "an a as their how to do when it is in from and that had or they with which why this he she his be on "
            + "there i about does has have can s t its her him we you my me our your").split(" "));
    private final List<String> words;
    private final Set<String> terms;
    private final Set<String> phrases = new HashSet<>();

    PassageTerms(String text) {
        words = WORD.matcher(text.toLowerCase(Locale.ROOT)).results().map(m -> m.group()).toList();
        terms = new HashSet<>(words);
        terms.removeAll(STOP);
        for (int i = 4; i < words.size(); i++) {
            phrases.add(String.join(" ", words.subList(i - 4, i + 1)));
        }
    }

    // Count each query term once. Common terms across the recall pool carry little evidence.
    static double[] relevance(String query, List<PassageTerms> passages) {
        double[] scores = new double[passages.size()];
        for (String term : new PassageTerms(query).terms) {
            long frequency = passages.stream().filter(p -> p.terms.contains(term)).count();
            double weight = Math.log((1.0 + passages.size()) / (1 + frequency));
            for (int i = 0; i < passages.size(); i++) {
                if (passages.get(i).terms.contains(term)) scores[i] += weight;
            }
        }
        return scores;
    }

    boolean overlaps(PassageTerms other) {
        if (words.equals(other.words)) return true;
        int size = Math.min(phrases.size(), other.phrases.size());
        if (size < 10) return false;
        int shared = 0;
        for (var phrase : phrases) {
            if (other.phrases.contains(phrase) && ++shared >= size * .40) return true;
        }
        return false;
    }
}
