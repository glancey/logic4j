package io.github.logic4j.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Variable;
import org.junit.jupiter.api.Test;

class ConstructParserTest {

    @Test
    void parsesVariable() {
        Object node = ConstructParser.parse("x");
        assertInstanceOf(Variable.class, node);
        assertEquals("x", ((Term) node).symbol());
    }

    @Test
    void parsesConstant() {
        Object node = ConstructParser.parse("C");
        assertInstanceOf(Constant.class, node);
    }

    @Test
    void parsesOperation() {
        Object node = ConstructParser.parse("F(C, x)");
        assertInstanceOf(Operation.class, node);
        assertEquals("F(C, x)", ((Term) node).symbol());
    }

    @Test
    void parsesComparativeFormula() {
        Object node = ConstructParser.parse("(C = D)");
        assertInstanceOf(Comparative_Formula.class, node);
        assertEquals("(C = D)", ((Formula) node).symbol());
    }

    @Test
    void parsesRelationFormula() {
        Object node = ConstructParser.parse("p(x)");
        assertInstanceOf(Relation.class, node);
        assertEquals("p(x)", ((Formula) node).symbol());
    }

    @Test
    void parsesNegation() {
        Object node = ConstructParser.parse("~(C = D)");
        assertInstanceOf(Logical_Formula.class, node);
        assertEquals("~(C = D)", ((Formula) node).symbol());
    }

    @Test
    void parsesBinaryLogicalFormula() {
        Object node = ConstructParser.parse("(p(C) ∧ q(D))");
        assertInstanceOf(Logical_Formula.class, node);
        assertEquals("(p(C) ∧ q(D))", ((Formula) node).symbol());
    }

    @Test
    void parsesExistentialFormula() {
        Object node = ConstructParser.parse("(∀x(C = D))");
        assertInstanceOf(Existential_Formula.class, node);
        assertEquals("(∀x(C = D))", ((Formula) node).symbol());
    }

    @Test
    void parsesComparativeWithoutOuterParentheses() {
        Object node = ConstructParser.parse("C = D");
        assertInstanceOf(Comparative_Formula.class, node);
        assertEquals("(C = D)", ((Formula) node).symbol());
    }

    @Test
    void parsesLogicalWithoutOuterParentheses() {
        Object node = ConstructParser.parse("p(C) ∧ q(D)");
        assertInstanceOf(Logical_Formula.class, node);
        assertEquals("(p(C) ∧ q(D))", ((Formula) node).symbol());
    }

    @Test
    void parsesQuantifiedWithoutOuterParentheses() {
        Object node = ConstructParser.parse("∀x(C = D)");
        assertInstanceOf(Existential_Formula.class, node);
        assertEquals("(∀x(C = D))", ((Formula) node).symbol());
    }

    @Test
    void parsesQuantifiedVariableAdjacentToRelationBody() {
        // the bound variable is immediately followed by its body, no separator
        Object node = ConstructParser.parse("(∃xp(x))");
        assertInstanceOf(Existential_Formula.class, node);
        assertEquals("(∃xp(x))", ((Formula) node).symbol());
    }

    @Test
    void roundTripsRenderedSymbol() {
        // whatever symbol() produces must parse back to an equal construct
        Formula original = new Logical_Formula(
                new Comparative_Formula(new Constant("C"), new Variable("x")),
                io.github.logic4j.primitives.Logical_Symbol.iff(),
                new Relation(new io.github.logic4j.primitives.Relation_Symbol("p", 1),
                        new io.github.logic4j.constructs.Term_List(
                                java.util.List.of(new Constant("D")))));
        assertEquals(original, ConstructParser.parse(original.symbol()));
    }

    @Test
    void toleratesSurroundingWhitespace() {
        assertEquals("(C = D)", ((Formula) ConstructParser.parse("   (C = D)   ")).symbol());
    }

    @Test
    void rejectsNull() {
        assertThrows(ParseException.class, () -> ConstructParser.parse(null));
    }

    @Test
    void rejectsEmpty() {
        assertThrows(ParseException.class, () -> ConstructParser.parse("   "));
    }

    @Test
    void rejectsTrailingInput() {
        assertThrows(ParseException.class, () -> ConstructParser.parse("C D"));
    }

    @Test
    void rejectsUnbalancedParenthesis() {
        assertThrows(ParseException.class, () -> ConstructParser.parse("(C = D"));
    }

    @Test
    void rejectsFormulaWhereTermExpected() {
        // the left side of '=' must be a term, not a formula
        assertThrows(ParseException.class, () -> ConstructParser.parse("(p(C) = D)"));
    }

    @Test
    void rejectsTermWhereFormulaExpected() {
        // the operands of a connective must be formulas, not bare terms
        assertThrows(ParseException.class, () -> ConstructParser.parse("(C ∧ D)"));
    }

    @Test
    void rejectsArityDrivenOperationError() {
        // trailing junk after a complete constant
        assertThrows(ParseException.class, () -> ConstructParser.parse("F()"));
    }
}
