package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Comparative_FormulaTest {

    @Test
    void symbolRendersEquality() {
        Comparative_Formula f = new Comparative_Formula(new Constant("c"), new Variable("X"));
        assertEquals("(c = X)", f.symbol());
    }

    @Test
    void rejectsNullLeft() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparative_Formula(null, new Constant("c")));
    }

    @Test
    void rejectsNullRight() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparative_Formula(new Constant("c"), null));
    }

    @Test
    void equalsAndHashCode() {
        Comparative_Formula a = new Comparative_Formula(new Constant("c"), new Constant("d"));
        Comparative_Formula b = new Comparative_Formula(new Constant("c"), new Constant("d"));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
