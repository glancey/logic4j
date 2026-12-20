package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class Term_ListTest {

    @Test
    void symbolIsSpaceSeparated() {
        Term_List list = new Term_List(List.of(new Constant("C"), new Variable("x")));
        assertEquals("C x", list.symbol());
    }

    @Test
    void emptyListRendersAsEmptyString() {
        assertEquals("", new Term_List(List.of()).symbol());
    }

    @Test
    void singleTermRendersWithoutSeparator() {
        assertEquals("C", new Term_List(List.of(new Constant("C"))).symbol());
    }

    @Test
    void storesDefensiveCopy() {
        List<Term> source = new ArrayList<>(List.of(new Constant("C")));
        Term_List list = new Term_List(source);
        source.add(new Constant("D"));
        assertEquals("C", list.symbol());
    }

    @Test
    void storedTermsAreUnmodifiable() {
        Term_List list = new Term_List(List.of(new Constant("C")));
        assertThrows(UnsupportedOperationException.class,
                () -> list.terms().add(new Constant("D")));
    }

    @Test
    void equalsAndHashCode() {
        Term_List a = new Term_List(List.of(new Constant("C"), new Variable("x")));
        Term_List b = new Term_List(List.of(new Constant("C"), new Variable("x")));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
