package com.contextqa.service;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.ToXMLContentHandler;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.text.BreakIterator;
import java.util.Locale;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DocumentParsingService {

    private final EmbeddingProvider provider;
    private static final int OVERLAP_TOKENS = 64;

    private static final Pattern CHAPTER = Pattern.compile(
            "(?i:chapter)\\s+(?:\\d+|[IVXLCDMivxlcdm]+)[.:]?(?:\\s+[-–—:]?\\s*\\p{Lu}[^.!?\\n]{0,100})?");
    private static final Pattern CHAPTER_LABEL = Pattern.compile(
            "(?i:chapter)\\s+(?:\\d+|[IVXLCDMivxlcdm]+)[.:]?");
    private static final Pattern UPPERCASE_TITLE = Pattern.compile(
            "\\p{Lu}[\\p{Lu}\\p{N} ’'&,–—-]{1,99}");

    // Step 1: Extract structured XML from any file using Tika
    public String extractXml(InputStream inputStream) {
        try {
            ToXMLContentHandler handler = new ToXMLContentHandler();
            Metadata metadata = new Metadata();
            AutoDetectParser parser = new AutoDetectParser();
            parser.parse(inputStream, handler, metadata);
            return handler.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to extract text from file: " + e.getMessage());
        }
    }

    // Step 2: Parse XML into sections using heading tags
    public List<Section> detectSections(String xml) {
        List<Section> sections = new ArrayList<>();

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(
                    new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))
            );

            // Get all <p> tags across the whole document
            NodeList paragraphs = doc.getElementsByTagName("p");

            String currentTitle = "Introduction";
            boolean sawHeading = false;
            StringBuilder currentContent = new StringBuilder();

            for (int i = 0; i < paragraphs.getLength(); i++) {
                String text = paragraphs.item(i).getTextContent().trim();
                if (text.isBlank()) continue;

                boolean chapter = CHAPTER.matcher(text).matches();
                if (chapter || isHeading(text)) {
                    // PDF extraction often separates the chapter number and title.
                    if (chapter && CHAPTER_LABEL.matcher(text).matches()) {
                        int next = i + 1;
                        while (next < paragraphs.getLength() && paragraphs.item(next).getTextContent().isBlank()) {
                            next++;
                        }
                        if (next < paragraphs.getLength()) {
                            String title = paragraphs.item(next).getTextContent().strip();
                            if (UPPERCASE_TITLE.matcher(title).matches() && !CHAPTER.matcher(title).matches()) {
                                text += " " + title;
                                i = next;
                            }
                        }
                    }
                    if (chapter && !sawHeading) currentTitle = "Front matter";
                    sawHeading = true;
                    if (!currentContent.isEmpty()) {
                        sections.add(new Section(currentTitle, currentContent.toString().trim()));
                    }
                    currentTitle = text;
                    currentContent = new StringBuilder();
                } else {
                    currentContent.append(text).append(" ");
                }
            }

            // Add last section
            if (!currentContent.isEmpty()) {
                sections.add(new Section(currentTitle, currentContent.toString().trim()));
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to parse document structure: " + e.getMessage());
        }

        if (sections.isEmpty()) {
            throw new IllegalArgumentException("No readable paragraphs found");
        }

        return sections;
    }

    private boolean isHeading(String text) {
        if (text.isBlank() || text.length() > 80) return false;
        if (text.startsWith("#")) return true;
        if (text.matches("^\\d+\\.\\s+[A-Z].*")) return true;   // "1. Document Overview"
        if (text.matches("^\\d+\\.\\d+\\s+[A-Z].*")) return true; // "2.1 Nested Heading"
        return false;
    }

    // Prefer whole sentences. Split unusually long sentences at word boundaries.
    public List<String> chunkText(String text) {
        List<String> units = new ArrayList<>();
        BreakIterator sentences = BreakIterator.getSentenceInstance(Locale.ROOT);
        sentences.setText(text);
        int start = sentences.first();
        for (int end = sentences.next(); end != BreakIterator.DONE; end = sentences.next()) {
            String sentence = text.substring(start, end).strip();
            start = end;
            if (sentence.isEmpty()) continue;
            if (provider.tokenCount(sentence) <= provider.maxTokens()) {
                units.add(sentence);
            } else {
                units.addAll(List.of(sentence.split("\\s+")));
            }
        }

        List<String> chunks = new ArrayList<>();
        int[] sizes = units.stream().mapToInt(provider::tokenCount).toArray();
        for (int first = 0; first < units.size();) {
            int end = first;
            int count = 0;
            while (end < units.size() && count + sizes[end] <= provider.maxTokens()) {
                count += sizes[end++];
            }
            if (end == first) throw new IllegalArgumentException("Word exceeds model input limit");
            chunks.add(String.join(" ", units.subList(first, end)));
            if (end == units.size()) break;

            int next = end;
            int overlap = 0;
            while (next > first + 1 && overlap + sizes[next - 1] <= OVERLAP_TOKENS
                    && overlap + sizes[next - 1] + sizes[end] <= provider.maxTokens()) {
                overlap += sizes[--next];
            }
            first = next;
        }
        return chunks;
    }

    public record Section(String title, String content) {}
}