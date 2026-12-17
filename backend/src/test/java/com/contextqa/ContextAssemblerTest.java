package com.contextqa;

import com.contextqa.repository.ContextRepository.Chunk;
import com.contextqa.service.ContextAssembler;
import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.EncodingType;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ContextAssemblerTest {
    private final ContextAssembler assembler = new ContextAssembler();
    private final UUID doc = UUID.randomUUID(), section = UUID.randomUUID();

    private Chunk chunk(UUID parent, int position, String content) {
        return new Chunk(UUID.randomUUID(), doc, "Example", "demo.pdf", parent, "Chapter",
                null, position, content);
    }

    @Test void mergesOrderedSiblingsButNeverOtherChapters() {
        var a = chunk(section,0,"First sentence. Second sentence.");
        var b = chunk(section,1,"Second sentence. Third sentence.");
        var c = chunk(section,2,"Third sentence. Last sentence.");
        var other = chunk(UUID.randomUUID(),2,"Unrelated.");
        var context = assembler.assemble(List.of(b.id(), a.id()),List.of(other,c,b,a),2000);
        assertEquals(1,context.sources().size());
        var source = context.sources().getFirst();
        assertEquals("First sentence. Second sentence. Third sentence. Last sentence.",source.content());
        assertEquals(3,source.chunks().size());
        assertEquals(2,source.chunks().getFirst().retrievalRank());
        assertNull(source.chunks().getLast().retrievalRank());
        assertEquals(2,context.selectedHits());
    }

    @Test void budgetsIncludeHeadersAndPrioritizeDirectMatches() {
        var a = chunk(section,0,"Coffee ".repeat(60));
        var neighbour = chunk(section,1,"Tea ".repeat(80));
        var b = chunk(section,4,"Water ".repeat(60));
        var input = List.of(a.id(), b.id());
        var context = assembler.assemble(input,List.of(a,neighbour,b),160);
        assertEquals(2,context.sources().size());
        assertTrue(context.budgetLimited());
        assertFalse(context.text().contains("Tea"));
        var tokenizer = Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);
        assertEquals(tokenizer.countTokensOrdinary(context.text()),context.tokens());
        assertTrue(context.tokens() <= 160 && context.tokens() > 125);
        assertEquals(1,assembler.assemble(input,List.of(a,b),context.tokens()-1).selectedHits());
    }

    @Test void dropsRepeatedTextAndHandlesNoHits() {
        var a = chunk(section,1,"Same text.");
        var b = chunk(section,5,"Same  text.");
        var context = assembler.assemble(List.of(a.id(),b.id()),List.of(a,b),2000);
        assertEquals(1,context.sources().size());
        assertEquals(0,assembler.assemble(List.of(),List.of(),2000).tokens());
    }
}
