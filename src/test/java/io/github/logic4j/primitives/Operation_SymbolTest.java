package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Operation_SymbolTest {

    @Test
    void acceptsValidSymbolAndArity() {
        Operation_Symbol f = new Operation_Symbol("F", 1);
        assertEquals("F", f.symbol());
        assertEquals(1, f.arity());
    }

    @Test
    void acceptsZeroArity() {
        // arity 0 denotes a nullary operation (an individual constant)
        Operation_Symbol f = new Operation_Symbol("F", 0);
        assertEquals(0, f.arity());
    }

    @Test
    void rejectsNegativeArity() {
        assertThrows(IllegalArgumentException.class, () -> new Operation_Symbol("F", -1));
    }

    @Test
    void rejectsBlankSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Operation_Symbol(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new Operation_Symbol("  ", 1));
    }

    @Test
    void rejectsLowerCaseInitialSymbol() {
        // lower-case initials are reserved for relation symbols and variables
        assertThrows(IllegalArgumentException.class, () -> new Operation_Symbol("f", 1));
    }

    @Test
    void rejectsLogicalSymbol() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation_Symbol(String.valueOf(Logical_Symbol.AND), 1));
    }

    @Test
    void rejectsSymbolContainingPrime() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation_Symbol("F" + Individual_Variable.PRIME, 1));
    }
}
