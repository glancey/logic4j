package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.primitives.Relation_Symbol;
import java.util.List;
import org.junit.jupiter.api.Test;

class RelationTest {

    private static Term_List args(Term... terms) {
        return new Term_List(List.of(terms));
    }

    @Test
    void symbolRendersRelationWithArguments() {
        Relation r = new Relation(
                new Relation_Symbol("r_p", 2),
                args(new Constant("c"), new Variable("X")));
        assertEquals("r_p(c, X)", r.symbol());
    }

    @Test
    void rejectsNullRelation() {
        assertThrows(IllegalArgumentException.class,
                () -> new Relation(null, args(new Constant("c"))));
    }

    @Test
    void rejectsNullArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> new Relation(new Relation_Symbol("r_p", 1), null));
    }

    @Test
    void rejectsArityMismatch() {
        assertThrows(IllegalArgumentException.class,
                () -> new Relation(new Relation_Symbol("r_p", 2), args(new Constant("c"))));
    }

    @Test
    void equalsAndHashCode() {
        Relation a = new Relation(new Relation_Symbol("r_p", 1), args(new Constant("c")));
        Relation b = new Relation(new Relation_Symbol("r_p", 1), args(new Constant("c")));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
