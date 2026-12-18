package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Individual_Constant;
import org.junit.jupiter.api.Test;

class ConstantTest {

    @Test
    void symbolFromUnderlyingConstant() {
        Constant c = new Constant(new Individual_Constant("c"));
        assertEquals("c", c.symbol());
    }

    @Test
    void symbolFromStringConstructor() {
        assertEquals("c", new Constant("c").symbol());
    }

    @Test
    void stringConstructorAndComponentConstructorAreEqual() {
        assertEquals(new Constant(new Individual_Constant("d")), new Constant("d"));
    }

    @Test
    void rejectsNullConstant() {
        assertThrows(IllegalArgumentException.class,
                () -> new Constant((Individual_Constant) null));
    }

    @Test
    void stringConstructorRejectsInvalidSymbol() {
        // upper-case is an individual variable, not a valid constant symbol
        assertThrows(IllegalArgumentException.class, () -> new Constant("C"));
    }

    @Test
    void equalsAndHashCode() {
        assertEquals(new Constant("c"), new Constant("c"));
        assertEquals(new Constant("c").hashCode(), new Constant("c").hashCode());
        assertNotEquals(new Constant("c"), new Constant("d"));
    }
}
