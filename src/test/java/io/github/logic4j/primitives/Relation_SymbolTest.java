package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Relation_SymbolTest {

    @Test
    void acceptsLowerCaseInitialSymbolAndPositiveArity() {
        Relation_Symbol r = new Relation_Symbol("loves", 2);
        assertEquals("loves", r.symbol());
        assertEquals(2, r.arity());
    }

    @Test
    void acceptsSingleLowerCaseLetterSymbol() {
        // a bare lower-case letter is a valid relation symbol even though the
        // same spelling denotes an individual variable as a term
        Relation_Symbol r = new Relation_Symbol("p", 1);
        assertEquals("p", r.symbol());
    }

    @Test
    void rejectsUpperCaseInitialSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("Loves", 2));
    }

    @Test
    void rejectsNonPositiveArity() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("loves", 0));
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("loves", -1));
    }

    @Test
    void rejectsBlankSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol(null, 2));
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("  ", 2));
    }

    @Test
    void rejectsSymbolContainingPrime() {
        assertThrows(IllegalArgumentException.class,
                () -> new Relation_Symbol("loves" + Individual_Variable.PRIME, 2));
    }
}
