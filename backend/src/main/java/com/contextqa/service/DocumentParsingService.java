package com.contextqa.service;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.ToXMLContentHandler;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class DocumentParsingService {

    private static final int MAX_WORDS_PER_LEAF = 400;
    private static final int OVERLAP_WORDS = 50;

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
            StringBuilder currentContent = new StringBuilder();

            for (int i = 0; i < paragraphs.getLength(); i++) {
                String text = paragraphs.item(i).getTextContent().trim();
                if (text.isBlank()) continue;

                if (isHeading(text)) {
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
            sections.add(new Section("Document", xml));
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

    // Step 3: Split section content into overlapping chunks (leaves)
    public List<String> chunkText(String text) {
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();

        int start = 0;
        while (start < words.length) {
            int end = Math.min(start + MAX_WORDS_PER_LEAF, words.length);
            StringBuilder chunk = new StringBuilder();
            for (int i = start; i < end; i++) {
                chunk.append(words[i]).append(" ");
            }
            chunks.add(chunk.toString().trim());
            if (end == words.length) break;
            start += MAX_WORDS_PER_LEAF - OVERLAP_WORDS;
        }

        return chunks;
    }

    public record Section(String title, String content) {}
}