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
    void acceptsAnyUserDefinedString() {
        // the symbol is an arbitrary non-blank string: any case, length or
        // Unicode content (a single lower-case letter still denotes a variable
        // when used as a bare term, but is a valid relation symbol here)
        assertEquals("p", new Relation_Symbol("p", 1).symbol());
        assertEquals("Loves", new Relation_Symbol("Loves", 2).symbol());
        assertEquals("r_p", new Relation_Symbol("r_p", 1).symbol());
        assertEquals("≤", new Relation_Symbol("≤", 2).symbol());
    }

    @Test
    void rejectsNonPositiveArity() {
        // arity cannot be 0 (or negative): a relation takes at least one argument
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("loves", 0));
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("loves", -1));
    }

    @Test
    void rejectsComma() {
        assertThrows(IllegalArgumentException.class, () -> new Relation_Symbol("a,b", 2));
    }

    @Test
    void rejectsLogicalSymbol() {
        assertThrows(IllegalArgumentException.class,
                () -> new Relation_Symbol(String.valueOf(Logical_Symbol.AND), 2));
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
