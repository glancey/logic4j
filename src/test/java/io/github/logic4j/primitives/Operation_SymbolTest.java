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
    void acceptsAnySingleCharacter() {
        // any single character is a valid operation symbol: lower-case, digits,
        // punctuation and Unicode (including astral code points)
        assertEquals("f", new Operation_Symbol("f", 1).symbol());
        assertEquals("7", new Operation_Symbol("7", 1).symbol());
        assertEquals("λ", new Operation_Symbol("λ", 2).symbol());
        assertEquals("𝔽", new Operation_Symbol("𝔽", 1).symbol());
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
    void rejectsMultipleCharacters() {
        assertThrows(IllegalArgumentException.class, () -> new Operation_Symbol("FG", 1));
    }

    @Test
    void rejectsComma() {
        assertThrows(IllegalArgumentException.class, () -> new Operation_Symbol(",", 1));
    }

    @Test
    void rejectsLogicalSymbol() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation_Symbol(String.valueOf(Logical_Symbol.AND), 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Operation_Symbol(String.valueOf(Logical_Symbol.LEFT), 1));
    }

    @Test
    void rejectsSymbolContainingPrime() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation_Symbol("F" + Individual_Variable.PRIME, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Operation_Symbol(String.valueOf(Individual_Variable.PRIME), 1));
    }
}
