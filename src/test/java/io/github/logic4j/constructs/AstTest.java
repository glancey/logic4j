package io.github.logic4j.constructs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.logic4j.primitives.Logical_Symbol;
import io.github.logic4j.primitives.Relation_Symbol;
import java.util.List;
import org.junit.jupiter.api.Test;

class AstTest {

    @Test
    void rendersALeafTerm() {
        assertEquals("Variable x", Ast.render(new Variable("x")));
    }

    @Test
    void rendersAComparativeWithTwoChildren() {
        Formula comparative = new Comparative_Formula(new Constant("C"), new Constant("D"));
        assertEquals("""
                Comparative_Formula =
                ├─ Constant C
                └─ Constant D""", Ast.render(comparative));
    }

    @Test
    void rendersNestedStructureWithGuides() {
        // (p(C) ∧ q(D))
        Formula formula = new Logical_Formula(
                new Relation(new Relation_Symbol("p", 1),
                        new Term_List(List.of(new Constant("C")))),
                Logical_Symbol.and(),
                new Relation(new Relation_Symbol("q", 1),
                        new Term_List(List.of(new Constant("D")))));
        assertEquals("""
                Logical_Formula ∧
                ├─ Relation p
                │  └─ Constant C
                └─ Relation q
                   └─ Constant D""", Ast.render(formula));
    }

    @Test
    void rendersNegationAndQuantifier() {
        // (∀x~p(x))
        Formula body = new Logical_Formula(Logical_Symbol.not(),
                new Relation(new Relation_Symbol("p", 1),
                        new Term_List(List.of(new Variable("x")))));
        Formula quantified = new Existential_Formula(new Variable("x"), body, Logical_Symbol.forEach());
        assertEquals("""
                Existential_Formula ∀x
                └─ Logical_Formula ~
                   └─ Relation p
                      └─ Variable x""", Ast.render(quantified));
    }
}
