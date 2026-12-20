package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Individual_VariableTest {

    @Test
    void acceptsSingleLowerCaseLetter() {
        assertEquals("a", new Individual_Variable("a").symbol());
        assertEquals("z", new Individual_Variable("z").symbol());
    }

    @Test
    void acceptsLetterFollowedByPrimes() {
        String one = "x" + Individual_Variable.PRIME;
        String two = "x" + Individual_Variable.PRIME + Individual_Variable.PRIME;
        assertEquals(one, new Individual_Variable(one).symbol());
        assertEquals(two, new Individual_Variable(two).symbol());
    }

    @Test
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable(null));
    }

    @Test
    void rejectsUpperCase() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable("A"));
    }

    @Test
    void rejectsMultipleLetters() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable("ab"));
    }

    @Test
    void rejectsNonLetter() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable("1"));
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable(""));
    }

    @Test
    void rejectsPrimeBeforeLetter() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Variable(Individual_Variable.PRIME + "a"));
    }
}
