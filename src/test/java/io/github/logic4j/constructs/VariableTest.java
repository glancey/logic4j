package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Individual_Variable;
import org.junit.jupiter.api.Test;

class VariableTest {

    @Test
    void symbolFromUnderlyingVariable() {
        Variable v = new Variable(new Individual_Variable("X"));
        assertEquals("X", v.symbol());
    }

    @Test
    void symbolFromStringConstructor() {
        assertEquals("X", new Variable("X").symbol());
    }

    @Test
    void stringConstructorAndComponentConstructorAreEqual() {
        assertEquals(new Variable(new Individual_Variable("Y")), new Variable("Y"));
    }

    @Test
    void rejectsNullVariable() {
        assertThrows(IllegalArgumentException.class,
                () -> new Variable((Individual_Variable) null));
    }

    @Test
    void stringConstructorRejectsInvalidSymbol() {
        // lower-case is not a valid individual variable symbol
        assertThrows(IllegalArgumentException.class, () -> new Variable("x"));
    }

    @Test
    void equalsAndHashCode() {
        assertEquals(new Variable("X"), new Variable("X"));
        assertEquals(new Variable("X").hashCode(), new Variable("X").hashCode());
        assertNotEquals(new Variable("X"), new Variable("Y"));
    }
}
