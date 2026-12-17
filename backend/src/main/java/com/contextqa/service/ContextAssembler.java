package com.contextqa.service;

import com.contextqa.repository.ContextRepository.Chunk;
import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class ContextAssembler {
    private static final Encoding TOKENIZER = Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);
    public record Reference(UUID nodeId, Integer chunkIndex, Integer retrievalRank) {}
    public record Source(String citation, UUID documentId, String title, String filename, UUID sectionId,
                         String section, List<Reference> chunks, String content) {}
    public record Context(String text, List<Source> sources, int tokens, int budget, String tokenizer,
                          int selectedHits, int totalHits, boolean budgetLimited) {}

    public Context assemble(List<UUID> ranked, List<Chunk> windows, int budget) {
        Map<UUID, Integer> ranks = new LinkedHashMap<>();
        Map<UUID, Integer> documentOrder = new LinkedHashMap<>();
        Map<UUID, Chunk> byId = new HashMap<>();
        for (Chunk chunk : windows) byId.put(chunk.id(), chunk);
        for (UUID id : ranked) {
            ranks.putIfAbsent(id, ranks.size() + 1);
            if (byId.containsKey(id)) documentOrder.putIfAbsent(byId.get(id).documentId(), documentOrder.size());
        }
        Comparator<Chunk> readingOrder = Comparator
                .comparingInt((Chunk c) -> documentOrder.getOrDefault(c.documentId(), Integer.MAX_VALUE))
                .thenComparing(Chunk::sectionTime, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Chunk::sectionId, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Chunk::position, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Chunk::id);
        var selected = new TreeSet<>(readingOrder);
        Set<String> seen = new HashSet<>();
        boolean limited = false;
        // Give every ranked passage a chance before spending any budget on neighbours.
        List<Chunk> candidates = new ArrayList<>();
        for (UUID id : ranks.keySet()) if (byId.containsKey(id)) candidates.add(byId.get(id));
        int direct = candidates.size();
        for (int i = 0; i < candidates.size(); i++) {
            Chunk chunk = candidates.get(i);
            String key = chunk.content().strip().replaceAll("\\s+", " ");
            if (key.isEmpty() || seen.contains(key)) continue;
            selected.add(chunk);
            var proposed = render(selected, ranks);
            if (TOKENIZER.countTokensOrdinary(format(proposed)) > budget) {
                selected.remove(chunk);
                limited = true;
                continue;
            }
            seen.add(key);
            if (i < direct) {
                windows.stream().filter(n -> !ranks.containsKey(n.id()) && adjacent(chunk,n))
                        .sorted(readingOrder).forEach(candidates::add);
            }
        }
        var sources = render(selected, ranks);
        String text = format(sources);
        int hits = (int) selected.stream().filter(c -> ranks.containsKey(c.id())).count();
        return new Context(text, sources, TOKENIZER.countTokensOrdinary(text), budget, "cl100k_base",
                hits, ranks.size(), limited);
    }

    private static boolean adjacent(Chunk a, Chunk b) {
        return a.documentId().equals(b.documentId()) && a.sectionId() != null && a.sectionId().equals(b.sectionId())
                && a.position() != null && b.position() != null && Math.abs((long) a.position() - b.position()) == 1;
    }

    private static List<Source> render(SortedSet<Chunk> selected, Map<UUID, Integer> ranks) {
        List<Source> sources = new ArrayList<>();
        List<Reference> refs = new ArrayList<>();
        Chunk previous = null;
        String content = "";
        for (Chunk c : selected) {
            if (previous != null && adjacent(previous,c)) {
                content = join(content, c.content());
            } else {
                if (previous != null) sources.add(source(sources.size()+1, previous, refs, content));
                refs = new ArrayList<>();
                content = c.content().strip();
            }
            refs.add(new Reference(c.id(), c.position(), ranks.get(c.id())));
            previous = c;
        }
        if (previous != null) sources.add(source(sources.size()+1, previous, refs, content));
        return sources;
    }

    private static Source source(int number, Chunk c, List<Reference> refs, String content) {
        return new Source("S" + number, c.documentId(), c.title(), c.filename(), c.sectionId(),
                c.section(), List.copyOf(refs), content);
    }

    private static String format(List<Source> sources) {
        return sources.stream().map(s -> "[" + s.citation() + "] " + s.title()
                + (s.section() == null ? "" : " — " + s.section()) + "\n" + s.content())
                .collect(Collectors.joining("\n\n"));
    }

    // Match the longest exact word boundary shared by successive chunk windows.
    static String join(String left, String right) {
        String[] a = left.strip().split("\\s+"), b = right.strip().split("\\s+");
        int common = Math.min(a.length, b.length);
        while (common > 0 && !Arrays.equals(a, a.length-common, a.length, b, 0, common)) common--;
        if (common == b.length) return left;
        return left + " " + String.join(" ", Arrays.copyOfRange(b, common, b.length));
    }
}
