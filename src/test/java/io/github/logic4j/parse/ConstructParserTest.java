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
        Object node = ConstructParser.parse("X");
        assertInstanceOf(Variable.class, node);
        assertEquals("X", ((Term) node).symbol());
    }

    @Test
    void parsesConstant() {
        Object node = ConstructParser.parse("c");
        assertInstanceOf(Constant.class, node);
    }

    @Test
    void parsesOperation() {
        Object node = ConstructParser.parse("f(c, X)");
        assertInstanceOf(Operation.class, node);
        assertEquals("f(c, X)", ((Term) node).symbol());
    }

    @Test
    void parsesComparativeFormula() {
        Object node = ConstructParser.parse("(c = d)");
        assertInstanceOf(Comparative_Formula.class, node);
        assertEquals("(c = d)", ((Formula) node).symbol());
    }

    @Test
    void parsesRelationFormula() {
        Object node = ConstructParser.parse("r_p(X)");
        assertInstanceOf(Relation.class, node);
        assertEquals("r_p(X)", ((Formula) node).symbol());
    }

    @Test
    void parsesNegation() {
        Object node = ConstructParser.parse("~(c = d)");
        assertInstanceOf(Logical_Formula.class, node);
        assertEquals("~(c = d)", ((Formula) node).symbol());
    }

    @Test
    void parsesBinaryLogicalFormula() {
        Object node = ConstructParser.parse("(r_p(c) ∧ r_q(d))");
        assertInstanceOf(Logical_Formula.class, node);
        assertEquals("(r_p(c) ∧ r_q(d))", ((Formula) node).symbol());
    }

    @Test
    void parsesExistentialFormula() {
        Object node = ConstructParser.parse("(∀X(c = d))");
        assertInstanceOf(Existential_Formula.class, node);
        assertEquals("(∀X(c = d))", ((Formula) node).symbol());
    }

    @Test
    void parsesQuantifiedVariableAdjacentToRelationBody() {
        // the bound variable is immediately followed by its body, no separator
        Object node = ConstructParser.parse("(∃Xr_p(X))");
        assertInstanceOf(Existential_Formula.class, node);
        assertEquals("(∃Xr_p(X))", ((Formula) node).symbol());
    }

    @Test
    void roundTripsRenderedSymbol() {
        // whatever symbol() produces must parse back to an equal construct
        Formula original = new Logical_Formula(
                new Comparative_Formula(new Constant("c"), new Variable("X")),
                io.github.logic4j.primitives.Logical_Symbol.iff(),
                new Relation(new io.github.logic4j.primitives.Relation_Symbol("r_p", 1),
                        new io.github.logic4j.constructs.Term_List(
                                java.util.List.of(new Constant("d")))));
        assertEquals(original, ConstructParser.parse(original.symbol()));
    }

    @Test
    void toleratesSurroundingWhitespace() {
        assertEquals("(c = d)", ((Formula) ConstructParser.parse("   (c = d)   ")).symbol());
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
        assertThrows(ParseException.class, () -> ConstructParser.parse("c d"));
    }

    @Test
    void rejectsUnbalancedParenthesis() {
        assertThrows(ParseException.class, () -> ConstructParser.parse("(c = d"));
    }

    @Test
    void rejectsFormulaWhereTermExpected() {
        // the left side of '=' must be a term, not a formula
        assertThrows(ParseException.class, () -> ConstructParser.parse("(r_p(c) = d)"));
    }

    @Test
    void rejectsTermWhereFormulaExpected() {
        // the operands of a connective must be formulas, not bare terms
        assertThrows(ParseException.class, () -> ConstructParser.parse("(c ∧ d)"));
    }

    @Test
    void rejectsArityDrivenOperationError() {
        // trailing junk after a complete constant
        assertThrows(ParseException.class, () -> ConstructParser.parse("f()"));
    }
}
