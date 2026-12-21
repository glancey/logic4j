package io.github.logic4j.validate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import org.junit.jupiter.api.Test;

class SentenceTest {

    // (∀x(x = P))
    private static final Existential_Formula FOR_EACH_X = new Existential_Formula(
            new Variable("x"),
            new Comparative_Formula(new Variable("x"), new Constant("P")),
            Logical_Symbol.forEach());

    @Test
    void quantifiedVariableIsABoundOccurrence() {
        assertTrue(Sentence.isBoundOccurrence(new Variable("x"), FOR_EACH_X));
    }

    @Test
    void unquantifiedVariableIsNotABoundOccurrence() {
        assertFalse(Sentence.isBoundOccurrence(new Variable("y"), FOR_EACH_X));
    }

    @Test
    void variableInAComparativeWithNoQuantifierIsNotBound() {
        Formula noQuantifier = new Comparative_Formula(new Variable("x"), new Constant("P"));
        assertFalse(Sentence.isBoundOccurrence(new Variable("x"), noQuantifier));
    }

    @Test
    void findsTheQuantifierNestedInsideACompoundFormula() {
        // ((P = Q) ∧ (∀x(x = P)))
        Formula compound = new Logical_Formula(
                new Comparative_Formula(new Constant("P"), new Constant("Q")),
                Logical_Symbol.and(),
                FOR_EACH_X);
        assertTrue(Sentence.isBoundOccurrence(new Variable("x"), compound));
    }

    @Test
    void unquantifiedVariableOccursFree() {
        Formula noQuantifier = new Comparative_Formula(new Variable("x"), new Constant("P"));
        assertTrue(Sentence.isFreeOccurrence(new Variable("x"), noQuantifier));
    }

    @Test
    void quantifiedVariableDoesNotOccurFree() {
        // in (∀x(x = P)) every x is bound
        assertFalse(Sentence.isFreeOccurrence(new Variable("x"), FOR_EACH_X));
    }

    @Test
    void absentVariableDoesNotOccurFree() {
        assertFalse(Sentence.isFreeOccurrence(new Variable("y"), FOR_EACH_X));
    }

    @Test
    void sameVariableCanBeBothBoundAndFree() {
        // ((∀x(x = P)) ∧ (x = Q)) — the right-hand x is free, the left-hand ones bound
        Formula mixed = new Logical_Formula(
                FOR_EACH_X,
                Logical_Symbol.and(),
                new Comparative_Formula(new Variable("x"), new Constant("Q")));
        assertTrue(Sentence.isFreeOccurrence(new Variable("x"), mixed));
        assertTrue(Sentence.isBoundOccurrence(new Variable("x"), mixed));
    }

    @Test
    void formulaWithNoFreeVariableIsASentence() {
        assertTrue(Sentence.isSentence(FOR_EACH_X));
    }

    @Test
    void formulaWithNoVariablesAtAllIsASentence() {
        Formula constantsOnly = new Comparative_Formula(new Constant("P"), new Constant("Q"));
        assertTrue(Sentence.isSentence(constantsOnly));
    }

    @Test
    void formulaWithAFreeVariableIsNotASentence() {
        Formula freeX = new Comparative_Formula(new Variable("x"), new Constant("P"));
        assertFalse(Sentence.isSentence(freeX));
    }

    @Test
    void formulaMixingBoundAndFreeIsNotASentence() {
        // ((∀x(x = P)) ∧ (x = Q)) has a free x
        Formula mixed = new Logical_Formula(
                FOR_EACH_X,
                Logical_Symbol.and(),
                new Comparative_Formula(new Variable("x"), new Constant("Q")));
        assertFalse(Sentence.isSentence(mixed));
    }
}
