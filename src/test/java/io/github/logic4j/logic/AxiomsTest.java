package io.github.logic4j.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import org.junit.jupiter.api.Test;

class AxiomsTest {

    private static final Comparative_Formula R =
            new Comparative_Formula(new Constant("P"), new Constant("Q"));

    @Test
    void aTautologyIsAnAxiom() {
        // (R → R) is true under every assignment
        Formula tautology = new Logical_Formula(R, Logical_Symbol.implies(), R);
        assertTrue(Axioms.isAxiom(tautology));
    }

    @Test
    void aNonTautologyIsNotAnAxiom() {
        assertFalse(Axioms.isAxiom(R));
    }

    @Test
    void theExistentialDefinitionIsAnAxiom() {
        // (∃xF1) ↔ ~(∀x~F1)
        Variable x = new Variable("x");
        Formula f1 = new Comparative_Formula(new Variable("x"), new Constant("P"));
        assertTrue(Axioms.isAxiom(Axioms.existentialDefinition(x, f1)));
    }

    @Test
    void aBareExistentialIsNotAnAxiom() {
        // (∃x(x = P)) alone does not match any axiom schema, and must not throw
        Variable x = new Variable("x");
        Formula existential = new Existential_Formula(
                x, new Comparative_Formula(x, new Constant("P")), Logical_Symbol.exists());
        assertFalse(Axioms.isAxiom(existential));
    }

    @Test
    void aUniversalInstantiationIsAnAxiom() {
        // (∀x(x = P)) → (Q = P), substituting the constant Q for x
        Variable x = new Variable("x");
        Formula f1 = new Comparative_Formula(x, new Constant("P"));
        Formula axiom = Axioms.universalInstantiation(x, f1, new Constant("Q"));
        assertTrue(Axioms.isAxiom(axiom));
    }

    @Test
    void instantiatingAVariableNotFreeIsStillAnAxiom() {
        // x does not occur free in (P = Q), so (∀x(P = Q)) → (P = Q)
        Variable x = new Variable("x");
        Formula axiom = Axioms.universalInstantiation(x, R, new Constant("Q"));
        assertTrue(Axioms.isAxiom(axiom));
    }

    @Test
    void capturingSubstitutionIsRejectedByTheBuilder() {
        // substituting y for x in (∃y(x = y)) would capture y
        Variable x = new Variable("x");
        Variable y = new Variable("y");
        Formula f1 = new Existential_Formula(
                y, new Comparative_Formula(x, y), Logical_Symbol.exists());
        assertThrows(IllegalArgumentException.class,
                () -> Axioms.universalInstantiation(x, f1, y));
    }

    @Test
    void capturingInstantiationIsNotAnAxiom() {
        // (∀x(∃y(x = y))) → (∃y(y = y)) captures y and so is not an axiom
        Variable x = new Variable("x");
        Variable y = new Variable("y");
        Formula f1 = new Existential_Formula(
                y, new Comparative_Formula(x, y), Logical_Symbol.exists());
        Formula captured = new Existential_Formula(
                y, new Comparative_Formula(y, y), Logical_Symbol.exists());
        Formula notAnAxiom = new Logical_Formula(
                new Existential_Formula(x, f1, Logical_Symbol.forEach()),
                Logical_Symbol.implies(),
                captured);
        assertFalse(Axioms.isAxiom(notAnAxiom));
    }

    @Test
    void universalDistributionIsAnAxiom() {
        // x not free in F1 = (P = Q)
        Variable x = new Variable("x");
        Formula f1 = R;
        Formula f2 = new Comparative_Formula(x, new Constant("P"));
        assertTrue(Axioms.isAxiom(Axioms.universalDistribution(x, f1, f2)));
    }

    @Test
    void distributionWithXFreeInF1IsRejectedByTheBuilder() {
        // x occurs free in F1 = (x = P)
        Variable x = new Variable("x");
        Formula f1 = new Comparative_Formula(x, new Constant("P"));
        Formula f2 = new Comparative_Formula(x, new Constant("Q"));
        assertThrows(IllegalArgumentException.class,
                () -> Axioms.universalDistribution(x, f1, f2));
    }

    @Test
    void reflexivityIsAnAxiom() {
        // any term equals itself: a variable, a constant, ...
        assertTrue(Axioms.isAxiom(Axioms.reflexivity(new Variable("x"))));
        assertTrue(Axioms.isAxiom(Axioms.reflexivity(new Constant("P"))));
        assertTrue(Axioms.isAxiom(new Comparative_Formula(new Constant("P"), new Constant("P"))));
    }

    @Test
    void equalityOfDistinctVariablesIsNotAReflexivityAxiom() {
        Formula distinct = new Comparative_Formula(new Variable("x"), new Variable("y"));
        assertFalse(Axioms.isAxiom(distinct));
    }

    @Test
    void distributionWithXFreeInF1IsNotAnAxiom() {
        // hand-built ∀x((x = P) → F2) → ((x = P) → ∀xF2) with x free in F1
        Variable x = new Variable("x");
        Formula f1 = new Comparative_Formula(x, new Constant("P"));
        Formula f2 = new Comparative_Formula(x, new Constant("Q"));
        Formula implication = new Logical_Formula(f1, Logical_Symbol.implies(), f2);
        Formula notAnAxiom = new Logical_Formula(
                new Existential_Formula(x, implication, Logical_Symbol.forEach()),
                Logical_Symbol.implies(),
                new Logical_Formula(f1, Logical_Symbol.implies(),
                        new Existential_Formula(x, f2, Logical_Symbol.forEach())));
        assertFalse(Axioms.isAxiom(notAnAxiom));
    }

    @Test
    void equalitySubstitutionIsAnAxiom() {
        // (P = Q) → ((P = X) ↔ (Q = X)), replacing P by Q in (P = X)
        Formula f1 = new Comparative_Formula(new Constant("P"), new Constant("X"));
        Formula axiom = Axioms.equalitySubstitution(new Constant("P"), new Constant("Q"), f1);
        assertTrue(Axioms.isAxiom(axiom));
    }

    @Test
    void equalitySubstitutionOfASubsetOfOccurrencesIsAnAxiom() {
        // replace only the first of two occurrences of P
        Formula f1 = new Logical_Formula(
                new Comparative_Formula(new Constant("P"), new Constant("X")),
                Logical_Symbol.and(),
                new Comparative_Formula(new Constant("P"), new Constant("Z")));
        Formula f2 = new Logical_Formula(
                new Comparative_Formula(new Constant("Q"), new Constant("X")),
                Logical_Symbol.and(),
                new Comparative_Formula(new Constant("P"), new Constant("Z")));
        Formula axiom = new Logical_Formula(
                new Comparative_Formula(new Constant("P"), new Constant("Q")),
                Logical_Symbol.implies(),
                new Logical_Formula(f1, Logical_Symbol.iff(), f2));
        assertTrue(Axioms.isAxiom(axiom));
    }

    @Test
    void capturingEqualitySubstitutionIsRejectedByTheBuilder() {
        // replacing x (which is bound) in (∃x(x = P)) would capture it
        Variable x = new Variable("x");
        Formula f1 = new Existential_Formula(
                x, new Comparative_Formula(x, new Constant("P")), Logical_Symbol.exists());
        assertThrows(IllegalArgumentException.class,
                () -> Axioms.equalitySubstitution(x, new Constant("Q"), f1));
    }

    @Test
    void anInconsistentReplacementIsNotAnAxiom() {
        // (P = Q) → ((P = X) ↔ (Q = Z)) — the right side changed by something other than P→Q
        Formula f1 = new Comparative_Formula(new Constant("P"), new Constant("X"));
        Formula f2 = new Comparative_Formula(new Constant("Q"), new Constant("Z"));
        Formula notAnAxiom = new Logical_Formula(
                new Comparative_Formula(new Constant("P"), new Constant("Q")),
                Logical_Symbol.implies(),
                new Logical_Formula(f1, Logical_Symbol.iff(), f2));
        assertFalse(Axioms.isAxiom(notAnAxiom));
    }
}
