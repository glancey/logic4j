package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Individual_Variable;
import org.junit.jupiter.api.Test;

class VariableTest {

    @Test
    void symbolFromUnderlyingVariable() {
        Variable v = new Variable(new Individual_Variable("x"));
        assertEquals("x", v.symbol());
    }

    @Test
    void symbolFromStringConstructor() {
        assertEquals("x", new Variable("x").symbol());
    }

    @Test
    void stringConstructorAndComponentConstructorAreEqual() {
        assertEquals(new Variable(new Individual_Variable("y")), new Variable("y"));
    }

    @Test
    void rejectsNullVariable() {
        assertThrows(IllegalArgumentException.class,
                () -> new Variable((Individual_Variable) null));
    }

    @Test
    void stringConstructorRejectsInvalidSymbol() {
        // upper-case is not a valid individual variable symbol
        assertThrows(IllegalArgumentException.class, () -> new Variable("X"));
    }

    @Test
    void equalsAndHashCode() {
        assertEquals(new Variable("x"), new Variable("x"));
        assertEquals(new Variable("x").hashCode(), new Variable("x").hashCode());
        assertNotEquals(new Variable("x"), new Variable("y"));
    }
}
