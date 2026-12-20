package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Comparative_FormulaTest {

    @Test
    void symbolRendersEquality() {
        Comparative_Formula f = new Comparative_Formula(new Constant("C"), new Variable("x"));
        assertEquals("(C = x)", f.symbol());
    }

    @Test
    void rejectsNullLeft() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparative_Formula(null, new Constant("C")));
    }

    @Test
    void rejectsNullRight() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparative_Formula(new Constant("C"), null));
    }

    @Test
    void equalsAndHashCode() {
        Comparative_Formula a = new Comparative_Formula(new Constant("C"), new Constant("D"));
        Comparative_Formula b = new Comparative_Formula(new Constant("C"), new Constant("D"));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
