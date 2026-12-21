package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Individual_Constant;
import org.junit.jupiter.api.Test;

class ConstantTest {

    @Test
    void symbolFromUnderlyingConstant() {
        Constant c = new Constant(new Individual_Constant("C"));
        assertEquals("C", c.symbol());
    }

    @Test
    void symbolFromStringConstructor() {
        assertEquals("C", new Constant("C").symbol());
    }

    @Test
    void stringConstructorAndComponentConstructorAreEqual() {
        assertEquals(new Constant(new Individual_Constant("D")), new Constant("D"));
    }

    @Test
    void rejectsNullConstant() {
        assertThrows(IllegalArgumentException.class,
                () -> new Constant((Individual_Constant) null));
    }

    @Test
    void stringConstructorRejectsInvalidSymbol() {
        // a constant symbol must be a single character
        assertThrows(IllegalArgumentException.class, () -> new Constant("CD"));
    }

    @Test
    void equalsAndHashCode() {
        assertEquals(new Constant("C"), new Constant("C"));
        assertEquals(new Constant("C").hashCode(), new Constant("C").hashCode());
        assertNotEquals(new Constant("C"), new Constant("D"));
    }
}
