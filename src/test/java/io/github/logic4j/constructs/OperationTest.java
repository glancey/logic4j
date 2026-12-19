package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Operation_Symbol;
import java.util.List;
import org.junit.jupiter.api.Test;

class OperationTest {

    private static Term_List args(Term... terms) {
        return new Term_List(List.of(terms));
    }

    @Test
    void symbolRendersOperatorWithArguments() {
        Operation op = new Operation(
                new Operation_Symbol("f", 2),
                args(new Constant("c"), new Variable("X")));
        assertEquals("f(c, X)", op.symbol());
    }

    @Test
    void symbolRendersUnaryOperation() {
        Operation op = new Operation(new Operation_Symbol("g", 1), args(new Constant("c")));
        assertEquals("g(c)", op.symbol());
    }

    @Test
    void rejectsNullOperator() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation(null, args(new Constant("c"))));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation(new Operation_Symbol("f", 1), null));
    }

    @Test
    void rejectsArityMismatch() {
        assertThrows(IllegalArgumentException.class,
                () -> new Operation(new Operation_Symbol("f", 2), args(new Constant("c"))));
    }

    @Test
    void rejectsZeroArityOperator() {
        // an arity-0 symbol is an individual constant, not an operation
        assertThrows(IllegalArgumentException.class,
                () -> new Operation(new Operation_Symbol("f", 0), args()));
    }

    @Test
    void equalsAndHashCode() {
        Operation a = new Operation(new Operation_Symbol("f", 1), args(new Constant("c")));
        Operation b = new Operation(new Operation_Symbol("f", 1), args(new Constant("c")));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
