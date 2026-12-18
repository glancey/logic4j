package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class Formula_ListTest {

    private static Formula atom(String left, String right) {
        return new Comparative_Formula(new Constant(left), new Constant(right));
    }

    @Test
    void symbolIsSpaceSeparated() {
        Formula_List list = new Formula_List(List.of(atom("a", "b"), atom("c", "d")));
        assertEquals("(a = b) (c = d)", list.symbol());
    }

    @Test
    void emptyListRendersAsEmptyString() {
        assertEquals("", new Formula_List(List.of()).symbol());
    }

    @Test
    void storesDefensiveCopy() {
        List<Formula> source = new ArrayList<>(List.of(atom("a", "b")));
        Formula_List list = new Formula_List(source);
        source.add(atom("c", "d"));
        assertEquals("(a = b)", list.symbol());
    }

    @Test
    void storedFormulasAreUnmodifiable() {
        Formula_List list = new Formula_List(List.of(atom("a", "b")));
        assertThrows(UnsupportedOperationException.class,
                () -> list.formulas().add(atom("c", "d")));
    }

    @Test
    void equalsAndHashCode() {
        Formula_List a = new Formula_List(List.of(atom("a", "b")));
        Formula_List b = new Formula_List(List.of(atom("a", "b")));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
