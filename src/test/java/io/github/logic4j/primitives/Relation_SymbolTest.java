package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Relation_SymbolTest {

    @Test
    void acceptsPrefixedSymbolAndPositiveArity() {
        Relation_Symbol r = new Relation_Symbol("r_loves", 2);
        assertEquals("r_loves", r.symbol());
        assertEquals(2, r.arity());
    }

    @Test
    void rejectsSymbolWithoutPrefix() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("loves", 2));
    }

    @Test
    void rejectsNonPositiveArity() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("r_loves", 0));
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("r_loves", -1));
    }

    @Test
    void rejectsBlankSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol(null, 2));
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("  ", 2));
    }

    @Test
    void rejectsSymbolContainingPrime() {
        assertThrows(IllegalArgumentException.class,
                () -> new Relation_Symbol("r_loves" + Individual_Variable.PRIME, 2));
    }
}
