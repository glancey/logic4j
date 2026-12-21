package io.github.logic4j.validate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.constructs.Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import io.github.logic4j.primitives.Relation_Symbol;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidatorTest {

    private static final Comparative_Formula R =
            new Comparative_Formula(new Constant("P"), new Constant("Q"));

    private static final Comparative_Formula S =
            new Comparative_Formula(new Constant("X"), new Constant("Z"));

    @Test
    void comparativeTakesItsAssignedTruthValue() {
        assertEquals('T', Validator.evaluate(R, Map.of(R, 'T')));
        assertEquals('F', Validator.evaluate(R, Map.of(R, 'F')));
    }

    @Test
    void negationFlipsTrueToFalse() {
        Formula notR = new Logical_Formula(Logical_Symbol.not(), R);
        assertEquals('F', Validator.evaluate(notR, Map.of(R, 'T')));
    }

    @Test
    void negationFlipsFalseToTrue() {
        Formula notR = new Logical_Formula(Logical_Symbol.not(), R);
        assertEquals('T', Validator.evaluate(notR, Map.of(R, 'F')));
    }

    @Test
    void rejectsComparativeWithNoAssignedValue() {
        assertThrows(IllegalArgumentException.class, () -> Validator.evaluate(R, Map.of()));
    }

    // Rule 1: k = l = T -> every binary connective is T
    @Test
    void bothTrueMakesEveryConnectiveTrue() {
        Map<Formula, Character> both = Map.of(R, 'T', S, 'T');
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.or()), both));
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.and()), both));
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.implies()), both));
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.iff()), both));
    }

    // Rule 2: k = T, l = F
    @Test
    void trueFalseByConnective() {
        Map<Formula, Character> tf = Map.of(R, 'T', S, 'F');
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.or()), tf));
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.and()), tf));
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.implies()), tf));
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.iff()), tf));
    }

    // Rule 3: k = F, l = T
    @Test
    void falseTrueByConnective() {
        Map<Formula, Character> ft = Map.of(R, 'F', S, 'T');
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.or()), ft));
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.and()), ft));
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.implies()), ft));
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.iff()), ft));
    }

    // Rule 4: k = l = F
    @Test
    void bothFalseByConnective() {
        Map<Formula, Character> both = Map.of(R, 'F', S, 'F');
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.or()), both));
        assertEquals('F', Validator.evaluate(binary(Logical_Symbol.and()), both));
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.implies()), both));
        assertEquals('T', Validator.evaluate(binary(Logical_Symbol.iff()), both));
    }

    @Test
    void sententialCombinationJoinsFormulasWithAConnectiveBetweenEachPair() {
        Sentential_Combination combination = new Sentential_Combination(
                List.of(R, S, R), List.of(Logical_Symbol.and(), Logical_Symbol.or()));
        assertEquals(3, combination.formulas().size());
        assertEquals(2, combination.connectives().size());
    }

    @Test
    void sententialCombinationRequiresOneFewerConnectiveThanFormulas() {
        assertThrows(IllegalArgumentException.class, () -> new Sentential_Combination(
                List.of(R, S), List.of(Logical_Symbol.and(), Logical_Symbol.or())));
    }

    @Test
    void impliesItselfIsATautology() {
        // R -> R is T for both R = T and R = F
        Sentential_Combination combination = new Sentential_Combination(
                List.of(R, R), List.of(Logical_Symbol.implies()));
        assertTrue(Validator.isTautology(combination));
    }

    @Test
    void orOfTwoDistinctFormulasIsNotATautology() {
        // R v S is F when both are F
        Sentential_Combination combination = new Sentential_Combination(
                List.of(R, S), List.of(Logical_Symbol.or()));
        assertFalse(Validator.isTautology(combination));
    }

    @Test
    void singleFalsifiableFormulaIsNotATautology() {
        Sentential_Combination combination =
                new Sentential_Combination(List.of(R), List.of());
        assertFalse(Validator.isTautology(combination));
    }

    @Test
    void formulaImplyingItselfIsATautology() {
        // (R -> R) over its nested formula tree
        Formula selfImplies = new Logical_Formula(R, Logical_Symbol.implies(), R);
        assertTrue(Validator.isTautology(selfImplies));
    }

    @Test
    void disjunctionOfDistinctFormulasIsNotATautology() {
        Formula rOrS = new Logical_Formula(R, Logical_Symbol.or(), S);
        assertFalse(Validator.isTautology(rOrS));
    }

    @Test
    void relationOrItsNegationIsATautology() {
        // R(x) ∨ ~R(x)
        Relation rx = new Relation(new Relation_Symbol("R", 1),
                new Term_List(List.of(new Variable("x"))));
        Formula excludedMiddle = new Logical_Formula(
                rx, Logical_Symbol.or(), new Logical_Formula(Logical_Symbol.not(), rx));
        assertTrue(Validator.isTautology(excludedMiddle));
    }

    private static Logical_Formula binary(Logical_Symbol connective) {
        return new Logical_Formula(R, connective, S);
    }
}
