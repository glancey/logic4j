package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Logical_Symbol;
import org.junit.jupiter.api.Test;

class Existential_FormulaTest {

    private static Formula atom() {
        return new Comparative_Formula(new Constant("C"), new Constant("D"));
    }

    @Test
    void symbolRendersUniversalQuantifier() {
        Existential_Formula f =
                new Existential_Formula(new Variable("x"), atom(), Logical_Symbol.forEach());
        assertEquals("(∀x(C = D))", f.symbol());
    }

    @Test
    void symbolRendersExistentialQuantifier() {
        Existential_Formula f =
                new Existential_Formula(new Variable("x"), atom(), Logical_Symbol.exists());
        assertEquals("(∃x(C = D))", f.symbol());
    }

    @Test
    void rejectsNullVariable() {
        assertThrows(IllegalArgumentException.class,
                () -> new Existential_Formula(null, atom(), Logical_Symbol.exists()));
    }

    @Test
    void rejectsNullFormula() {
        assertThrows(IllegalArgumentException.class,
                () -> new Existential_Formula(new Variable("x"), null, Logical_Symbol.exists()));
    }

    @Test
    void rejectsNullQuantifier() {
        assertThrows(IllegalArgumentException.class,
                () -> new Existential_Formula(new Variable("x"), atom(), null));
    }

    @Test
    void rejectsNonQuantifierLogicalSymbol() {
        // AND is a valid Logical_Symbol but not a quantifier
        assertThrows(IllegalArgumentException.class,
                () -> new Existential_Formula(new Variable("x"), atom(), Logical_Symbol.and()));
    }

    @Test
    void equalsAndHashCode() {
        Existential_Formula a =
                new Existential_Formula(new Variable("x"), atom(), Logical_Symbol.exists());
        Existential_Formula b =
                new Existential_Formula(new Variable("x"), atom(), Logical_Symbol.exists());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
