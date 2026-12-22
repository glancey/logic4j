package io.github.logic4j.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.logic4j.primitives.Logical_Symbol;
import java.io.IOException;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

class GrammarTest {

    @Test
    void grammarUsesTheActualLogicalSymbols() {
        String ebnf = Grammar.ebnf();
        assertTrue(ebnf.indexOf(Logical_Symbol.AND) >= 0);
        assertTrue(ebnf.indexOf(Logical_Symbol.EXISTS) >= 0);
        assertTrue(ebnf.indexOf(Logical_Symbol.FOR_EACH) >= 0);
        assertTrue(ebnf.contains("comparative"));
        assertTrue(ebnf.contains("quantified"));
    }

    @Test
    void committedGrammarFileMatchesTheGenerator() throws IOException {
        // regenerate with: java -cp target/classes io.github.logic4j.parse.Grammar
        assertEquals(Grammar.ebnf(), Files.readString(Grammar.FILE),
                "docs/grammar.ebnf is stale; rerun Grammar to regenerate it");
    }
}
