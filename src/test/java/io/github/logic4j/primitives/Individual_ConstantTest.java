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
    void wrapsNullaryOperationSymbol() {
        Operation_Symbol operation = new Operation_Symbol("c", 0);
        Individual_Constant c = new Individual_Constant(operation);
        assertEquals(operation, c.operation());
        assertEquals("c", c.symbol());
        assertEquals(new Individual_Constant("c"), c);
    }

    @Test
    void rejectsNullOperation() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Constant((Operation_Symbol) null));
    }

    @Test
    void rejectsNonNullaryOperation() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Constant(new Operation_Symbol("f", 1)));
    }

    @Test
    void rejectsBlankSymbol() {
        assertThrows(IllegalArgumentException.class,
                () -> new Individual_Constant((String) null));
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
