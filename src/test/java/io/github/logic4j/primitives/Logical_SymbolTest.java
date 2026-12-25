package io.github.logic4j.primitives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Logical_SymbolTest {

    @Test
    void acceptsEveryDefinedSymbol() {
        char[] symbols = {
            Logical_Symbol.AND, Logical_Symbol.OR, Logical_Symbol.IF, Logical_Symbol.IFF,
            Logical_Symbol.NOT, Logical_Symbol.FOR_EACH, Logical_Symbol.EXISTS,
            Logical_Symbol.EQUALS, Logical_Symbol.LESS_THAN, Logical_Symbol.GREATER_THAN,
            Logical_Symbol.LEFT, Logical_Symbol.RIGHT
        };
        for (char c : symbols) {
            assertEquals(c, new Logical_Symbol(c).symbol());
        }
    }

    @Test
    void rejectsUndefinedSymbol() {
        assertThrows(IllegalArgumentException.class, () -> new Logical_Symbol('x'));
        assertThrows(IllegalArgumentException.class, () -> new Logical_Symbol('&'));
    }

    @Test
    void factoryMethodsProduceExpectedSymbols() {
        assertEquals(Logical_Symbol.AND, Logical_Symbol.and().symbol());
        assertEquals(Logical_Symbol.OR, Logical_Symbol.or().symbol());
        assertEquals(Logical_Symbol.IF, Logical_Symbol.implies().symbol());
        assertEquals(Logical_Symbol.IFF, Logical_Symbol.iff().symbol());
        assertEquals(Logical_Symbol.NOT, Logical_Symbol.not().symbol());
        assertEquals(Logical_Symbol.FOR_EACH, Logical_Symbol.forEach().symbol());
        assertEquals(Logical_Symbol.EXISTS, Logical_Symbol.exists().symbol());
        assertEquals(Logical_Symbol.EQUALS, Logical_Symbol.eq().symbol());
        assertEquals(Logical_Symbol.LESS_THAN, Logical_Symbol.lessThan().symbol());
        assertEquals(Logical_Symbol.GREATER_THAN, Logical_Symbol.greaterThan().symbol());
        assertEquals(Logical_Symbol.LEFT, Logical_Symbol.left().symbol());
        assertEquals(Logical_Symbol.RIGHT, Logical_Symbol.right().symbol());
    }

    @Test
    void isSymbolReflectsMembership() {
        assertTrue(Logical_Symbol.isSymbol(Logical_Symbol.AND));
        assertFalse(Logical_Symbol.isSymbol('x'));
    }
}
