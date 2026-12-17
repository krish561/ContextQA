package com.contextqa.service;

import opennlp.tools.namefind.NameFinderME;
import opennlp.tools.namefind.TokenNameFinderModel;
import opennlp.tools.tokenize.SimpleTokenizer;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

@Component
public class EntityExtractor {
    public record Text(UUID id, String content) {}
    public record Entity(String name, String type, Set<String> aliases, Set<UUID> chunks) {}
    private record Candidate(String name, String type) {}
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> TITLES = Set.of("mr","mrs","ms","dr","professor","commissioner","sir","captain");
    private static final Set<String> COMMON = Set.of(("the this that he she they we you it his her more not "
            + "first while anyway will doctor wait sorry ask lord mom city department personal surely naturally slowly young old dirty").split(" "));
    private final Map<String, TokenNameFinderModel> models = new LinkedHashMap<>();

    public EntityExtractor() throws IOException {
        for (String type : List.of("person", "location", "organization")) {
            String path = "/eu/crydee/uima/opennlp/resources/en-ner-" + type + ".bin";
            try (var in = Objects.requireNonNull(getClass().getResourceAsStream(path), path)) {
                models.put(type, new TokenNameFinderModel(in));
            }
        }
    }

    static List<String> words(String text) {
        return WORD.matcher(text.toLowerCase(Locale.ROOT)).results().map(m -> m.group()).toList();
    }

    static Set<String> phrases(String text) {
        var tokens = words(text);
        Set<String> phrases = new HashSet<>();
        for (int i = 0; i < tokens.size(); i++) {
            for (int end = i + 1; end <= Math.min(tokens.size(), i + 6); end++) {
                phrases.add(String.join(" ", tokens.subList(i, end)));
            }
        }
        return phrases;
    }

    private static boolean proper(String token) {
        String key = token.toLowerCase(Locale.ROOT);
        return token.length() >= 3 && Character.isUpperCase(token.codePointAt(0))
                && token.chars().skip(1).allMatch(Character::isLowerCase)
                && !COMMON.contains(key) && !TITLES.contains(key);
    }

    public synchronized List<Entity> extract(List<Text> chunks) {
        // NameFinder has adaptive state. Keep it local to one document and request.
        Map<String, NameFinderME> finders = new LinkedHashMap<>();
        models.forEach((type, model) -> finders.put(type, new NameFinderME(model)));
        finders.values().forEach(NameFinderME::clearAdaptiveData);
        Map<String, Integer> pairs = new TreeMap<>();
        Map<Candidate, Double> votes = new LinkedHashMap<>();
        Map<String, Integer> occurrences = new HashMap<>(), capitalized = new HashMap<>();
        for (var chunk : chunks) {
            WORD.matcher(chunk.content()).results().forEach(word -> {
                String key = word.group().toLowerCase(Locale.ROOT);
                occurrences.merge(key, 1, Integer::sum);
                if (Character.isUpperCase(word.group().codePointAt(0))) capitalized.merge(key, 1, Integer::sum);
            });
            String[] tokens = SimpleTokenizer.INSTANCE.tokenize(chunk.content());
            for (int i = 1; i < tokens.length; i++) {
                if (proper(tokens[i-1]) && proper(tokens[i])) pairs.merge(tokens[i-1]+" "+tokens[i], 1, Integer::sum);
            }
            finders.forEach((type, finder) -> {
                for (var span : finder.find(tokens)) {
                    int start = span.getStart();
                    while (start < span.getEnd() && (tokens[start].equals(".") ||
                            TITLES.contains(tokens[start].toLowerCase(Locale.ROOT)))) start++;
                    if (start == span.getEnd() || span.getProb() < .55) continue;
                    String name = String.join(" ", Arrays.copyOfRange(tokens, start, span.getEnd()))
                            .replace(" .", ".").replace(" - ", "-").replace(" ’ ", "’").replace(" ' ", "'");
                    if (name.matches(".*[a-z]\\. .+") || name.contains("/") || !Character.isLetterOrDigit(name.charAt(name.length()-1))
                            || name.startsWith("While ") || name.startsWith("Young ")) continue;
                    if (name.matches("[A-Z]\\. [A-Z].+")) name = name.substring(3);
                    if (name.length() < 3 || name.length() > 100 || words(name).size() > 6
                            || !Character.isUpperCase(name.codePointAt(0)) || name.contains("\n")) continue;
                    votes.merge(new Candidate(name, type), span.getProb(), Double::sum);
                }
            });
        }
        finders.values().forEach(NameFinderME::clearAdaptiveData);
        Map<String, Candidate> names = new LinkedHashMap<>();
        votes.forEach((candidate, score) -> {
            String key = String.join(" ", words(candidate.name()));
            if (COMMON.contains(key) || key.endsWith("ly") && key.length() > 5 && score < 2) return;
            if (!key.contains(" ") && (capitalized.getOrDefault(key,0) < .65 * occurrences.getOrDefault(key,0)
                    || score < .9)) return;
            if (score >= .8 && !key.isBlank()) names.merge(key, candidate,
                    (a,b) -> votes.get(a) >= votes.get(b) ? a : b);
        });
        // Recover repeated full names when the tagger recognized only part of a name.
        Set<String> people = new HashSet<>();
        names.forEach((key, candidate) -> {
            if (candidate.type().equals("person")) people.addAll(words(key));
        });
        pairs.forEach((pair, count) -> {
            var parts = words(pair);
            if (count < 2 || parts.stream().noneMatch(people::contains)) return;
            if (parts.stream().anyMatch(t -> capitalized.getOrDefault(t, 0) < .9 * occurrences.get(t))) return;
            names.putIfAbsent(pair.toLowerCase(Locale.ROOT), new Candidate(pair, "person"));
        });
        // Only resolve a short person name when one full name owns it in this document.
        Map<String, Set<String>> owners = new HashMap<>();
        names.forEach((key, candidate) -> {
            var parts = words(key);
            if (!candidate.type().equals("person") || parts.size() < 2) return;
            for (String part : List.of(parts.getFirst(), parts.getLast())) {
                if (part.length() >= 3 && !COMMON.contains(part)
                        && capitalized.getOrDefault(part,0) >= .65 * occurrences.getOrDefault(part,0)) owners.computeIfAbsent(part, k -> new HashSet<>()).add(key);
            }
        });
        Map<String, String> aliasToName = new LinkedHashMap<>();
        names.keySet().forEach(k -> aliasToName.put(k,k));
        owners.forEach((alias, keys) -> {
            if (keys.size() == 1 && (!names.containsKey(alias) || names.get(alias).type().equals("person"))
                    && (names.containsKey(alias) || alias.equals(words(keys.iterator().next()).getLast())
                    && pairs.getOrDefault(names.get(keys.iterator().next()).name(), 0) >= 2))
                aliasToName.put(alias, keys.iterator().next());
        });
        Map<String, Entity> entities = new LinkedHashMap<>();
        aliasToName.forEach((alias, key) -> {
            var candidate = names.get(key);
            entities.computeIfAbsent(key, k -> new Entity(candidate.name(), candidate.type(),
                    new TreeSet<>(), new LinkedHashSet<>())).aliases().add(alias);
        });
        // Second pass links mentions missed by the model, including in distant chapters.
        for (var chunk : chunks) {
            for (String phrase : phrases(chunk.content())) {
                String key = aliasToName.get(phrase);
                if (key != null) entities.get(key).chunks().add(chunk.id());
            }
        }
        return entities.values().stream().filter(e -> !e.chunks().isEmpty()).toList();
    }
}
