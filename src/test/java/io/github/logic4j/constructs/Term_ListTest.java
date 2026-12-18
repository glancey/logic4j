package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class Term_ListTest {

    @Test
    void symbolIsSpaceSeparated() {
        Term_List list = new Term_List(List.of(new Constant("c"), new Variable("X")));
        assertEquals("c X", list.symbol());
    }

    @Test
    void emptyListRendersAsEmptyString() {
        assertEquals("", new Term_List(List.of()).symbol());
    }

    @Test
    void singleTermRendersWithoutSeparator() {
        assertEquals("c", new Term_List(List.of(new Constant("c"))).symbol());
    }

    @Test
    void storesDefensiveCopy() {
        List<Term> source = new ArrayList<>(List.of(new Constant("c")));
        Term_List list = new Term_List(source);
        source.add(new Constant("d"));
        assertEquals("c", list.symbol());
    }

    @Test
    void storedTermsAreUnmodifiable() {
        Term_List list = new Term_List(List.of(new Constant("c")));
        assertThrows(UnsupportedOperationException.class,
                () -> list.terms().add(new Constant("d")));
    }

    @Test
    void equalsAndHashCode() {
        Term_List a = new Term_List(List.of(new Constant("c"), new Variable("X")));
        Term_List b = new Term_List(List.of(new Constant("c"), new Variable("X")));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
