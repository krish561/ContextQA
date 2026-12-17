package com.contextqa;

import com.contextqa.service.DocumentParsingService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChapterParsingTest {
    private final DocumentParsingService parser = new DocumentParsingService(null);

    @Test
    void pairsChapterLabelsWithSeparateTitlesAndKeepsFrontMatter() {
        var sections = parser.detectSections("""
                <body><p>Dedication</p><p>Chapter 1.</p><p/><p>THE FIRST JOURNEY</p>
                <p>The train left.</p><p>Chapter 2.</p><p>ON THE ROAD</p><p>They returned.</p></body>
                """);
        assertEquals(3, sections.size());
        assertEquals("Front matter", sections.getFirst().title());
        assertEquals("Chapter 1. THE FIRST JOURNEY", sections.get(1).title());
        assertEquals("The train left.", sections.get(1).content());
        assertEquals("Chapter 2. ON THE ROAD", sections.getLast().title());
    }

    @Test
    void leavesOrdinaryProseAlone() {
        var sections = parser.detectSections("""
                <body><p>CHAPTER IV</p><p>Chapter 3 was different.</p>
                <p>Chapter 5: A Journey</p><p>They arrived.</p></body>
                """);
        assertEquals(2, sections.size());
        assertEquals("Chapter 3 was different.", sections.getFirst().content());
        assertEquals("Chapter 5: A Journey", sections.getLast().title());
    }
}
