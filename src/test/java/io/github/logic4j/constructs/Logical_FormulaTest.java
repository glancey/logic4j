package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Logical_Symbol;
import org.junit.jupiter.api.Test;

class Logical_FormulaTest {

    private static Formula atom(String left, String right) {
        return new Comparative_Formula(new Constant(left), new Constant(right));
    }

    @Test
    void symbolRendersBinaryConnective() {
        Logical_Formula f = new Logical_Formula(
                atom("A", "B"), Logical_Symbol.and(), atom("C", "D"));
        assertEquals("((A = B) ∧ (C = D))", f.symbol());
    }

    @Test
    void symbolRendersUnaryNegationViaConvenienceConstructor() {
        Logical_Formula f = new Logical_Formula(Logical_Symbol.not(), atom("A", "B"));
        assertEquals("~(A = B)", f.symbol());
    }

    @Test
    void negationConvenienceConstructorLeavesRightNull() {
        Logical_Formula f = new Logical_Formula(Logical_Symbol.not(), atom("A", "B"));
        assertEquals(null, f.right());
    }

    @Test
    void rejectsNullLeft() {
        assertThrows(IllegalArgumentException.class,
                () -> new Logical_Formula(null, Logical_Symbol.and(), atom("C", "D")));
    }

    @Test
    void rejectsNullConnective() {
        assertThrows(IllegalArgumentException.class,
                () -> new Logical_Formula(atom("A", "B"), null, atom("C", "D")));
    }

    @Test
    void rejectsNonConnectiveLogicalSymbol() {
        // EQUALS is a valid Logical_Symbol but not a connective
        assertThrows(IllegalArgumentException.class,
                () -> new Logical_Formula(atom("A", "B"), Logical_Symbol.eq(), atom("C", "D")));
    }

    @Test
    void rejectsQuantifierAsConnective() {
        assertThrows(IllegalArgumentException.class,
                () -> new Logical_Formula(atom("A", "B"), Logical_Symbol.forEach(), atom("C", "D")));
    }

    @Test
    void rejectsBinaryConnectiveWithNullRight() {
        assertThrows(IllegalArgumentException.class,
                () -> new Logical_Formula(atom("A", "B"), Logical_Symbol.and(), null));
    }

    @Test
    void rejectsNotWithNonNullRight() {
        assertThrows(IllegalArgumentException.class,
                () -> new Logical_Formula(atom("A", "B"), Logical_Symbol.not(), atom("C", "D")));
    }

    @Test
    void equalsAndHashCode() {
        Logical_Formula a = new Logical_Formula(atom("A", "B"), Logical_Symbol.or(), atom("C", "D"));
        Logical_Formula b = new Logical_Formula(atom("A", "B"), Logical_Symbol.or(), atom("C", "D"));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
