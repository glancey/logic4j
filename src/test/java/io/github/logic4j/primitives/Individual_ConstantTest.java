package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class Individual_ConstantTest {

    @Test
    void acceptsValidSymbolWithZeroArity() {
        Individual_Constant c = new Individual_Constant("c");
        assertEquals("c", c.symbol());
        assertEquals(0, c.arity());
    }

    @Test
    void rejectsBlankSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Constant(null));
        assertThrows(IllegalArgumentException.class, () -> new Individual_Constant("  "));
    }

    @Test
    void rejectsIndividualVariableSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Individual_Constant("C"));
    }

    @Test
    void rejectsLogicalSymbol() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Constant(String.valueOf(Logical_Symbol.EQUALS)));
    }

    @Test
    void rejectsSymbolContainingPrime() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Constant("c" + Individual_Variable.PRIME));
    }
}
