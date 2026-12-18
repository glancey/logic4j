package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Individual_VariableTest {

    @Test
    void acceptsSingleUpperCaseLetter() {
        assertEquals("A", new Individual_Variable("A").symbol());
        assertEquals("Z", new Individual_Variable("Z").symbol());
    }

    @Test
    void acceptsLetterFollowedByPrimes() {
        String one = "X" + Individual_Variable.PRIME;
        String two = "X" + Individual_Variable.PRIME + Individual_Variable.PRIME;
        assertEquals(one, new Individual_Variable(one).symbol());
        assertEquals(two, new Individual_Variable(two).symbol());
    }

    @Test
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable(null));
    }

    @Test
    void rejectsLowerCase() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable("a"));
    }

    @Test
    void rejectsMultipleLetters() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable("AB"));
    }

    @Test
    void rejectsNonLetter() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable("1"));
        assertThrows(IllegalArgumentException.class, () -> new Individual_Variable(""));
    }

    @Test
    void rejectsPrimeBeforeLetter() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Variable(Individual_Variable.PRIME + "A"));
    }
}
