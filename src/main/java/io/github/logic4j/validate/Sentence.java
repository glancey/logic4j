package io.github.logic4j.validate;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Formula_List;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.constructs.Variable;
import java.util.HashSet;
import java.util.Set;

/**
 * Definitions about the variables of a formula, building towards the notion of
 * a sentence (a formula with no free variables).
 */
public final class Sentence {

    private Sentence() {
    }

    /**
     * Reports whether variable {@code x} is a <em>bound occurrence</em> in formula
     * {@code r}: whether {@code x} lies within a subformula {@code S} of {@code r}
     * of the form {@code (∀xT)} or {@code (∃xT)} (a quantification over {@code x}),
     * where {@code T} is itself a formula.
     *
     * @param x the variable
     * @param r the formula to search
     * @return {@code true} if {@code x} occurs bound in {@code r}
     */
    public static boolean isBoundOccurrence(Variable x, Formula r) {
        switch (r) {
            case Existential_Formula quantified -> {
                if (quantified.variable().equals(x)) {
                    return true;
                }
                return isBoundOccurrence(x, quantified.formula());
            }
            case Logical_Formula logical -> {
                return isBoundOccurrence(x, logical.left())
                        || (logical.right() != null && isBoundOccurrence(x, logical.right()));
            }
            case Formula_List list -> {
                return list.formulas().stream().anyMatch(f -> isBoundOccurrence(x, f));
            }
            default -> {
                // comparative and relation formulas contain no quantifiers
                return false;
            }
        }
    }

    /**
     * Reports whether variable {@code x} has a <em>free occurrence</em> in formula
     * {@code r}: an occurrence of {@code x} that is not bound, i.e. not within the
     * scope {@code T} of any subformula of the form {@code (∀xT)} or {@code (∃xT)}.
     *
     * @param x the variable
     * @param r the formula to search
     * @return {@code true} if {@code x} occurs free in {@code r}
     */
    public static boolean isFreeOccurrence(Variable x, Formula r) {
        return hasFreeOccurrence(x, r, false);
    }

    /** @param bound whether we are inside the scope of a quantifier over {@code x}. */
    private static boolean hasFreeOccurrence(Variable x, Formula r, boolean bound) {
        switch (r) {
            case Comparative_Formula comparative -> {
                return !bound
                        && (occursIn(x, comparative.left()) || occursIn(x, comparative.right()));
            }
            case Relation relation -> {
                return !bound && occursIn(x, relation.arguments());
            }
            case Logical_Formula logical -> {
                return hasFreeOccurrence(x, logical.left(), bound)
                        || (logical.right() != null
                                && hasFreeOccurrence(x, logical.right(), bound));
            }
            case Existential_Formula quantified -> {
                boolean innerBound = bound || quantified.variable().equals(x);
                return hasFreeOccurrence(x, quantified.formula(), innerBound);
            }
            case Formula_List list -> {
                return list.formulas().stream().anyMatch(f -> hasFreeOccurrence(x, f, bound));
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * Reports whether {@code r} is a <em>sentence</em>: a formula in which no
     * variable has a free occurrence.
     *
     * @param r the formula to test
     * @return {@code true} if {@code r} has no free variables
     */
    public static boolean isSentence(Formula r) {
        Set<Variable> variables = new HashSet<>();
        collectVariables(r, variables);
        return variables.stream().noneMatch(x -> isFreeOccurrence(x, r));
    }

    /** Collects every variable occurring in {@code r}, bound or free. */
    private static void collectVariables(Formula r, Set<Variable> variables) {
        switch (r) {
            case Comparative_Formula comparative -> {
                collectVariables(comparative.left(), variables);
                collectVariables(comparative.right(), variables);
            }
            case Relation relation -> collectVariables(relation.arguments(), variables);
            case Logical_Formula logical -> {
                collectVariables(logical.left(), variables);
                if (logical.right() != null) {
                    collectVariables(logical.right(), variables);
                }
            }
            case Existential_Formula quantified -> {
                variables.add(quantified.variable());
                collectVariables(quantified.formula(), variables);
            }
            case Formula_List list -> list.formulas().forEach(f -> collectVariables(f, variables));
            default -> { }
        }
    }

    /** Collects every variable occurring in {@code term}. */
    private static void collectVariables(Term term, Set<Variable> variables) {
        switch (term) {
            case Variable variable -> variables.add(variable);
            case Operation operation -> collectVariables(operation.arguments(), variables);
            case Term_List list -> list.terms().forEach(t -> collectVariables(t, variables));
            case Constant ignored -> { }
            default -> { }
        }
    }

    /** @return the set of variables occurring in {@code term}. */
    public static Set<Variable> variablesOf(Term term) {
        Set<Variable> variables = new HashSet<>();
        collectVariables(term, variables);
        return variables;
    }

    /** @return whether variable {@code x} occurs anywhere in {@code term}. */
    public static boolean occursIn(Variable x, Term term) {
        switch (term) {
            case Variable variable -> {
                return variable.equals(x);
            }
            case Operation operation -> {
                return occursIn(x, operation.arguments());
            }
            case Term_List list -> {
                return list.terms().stream().anyMatch(t -> occursIn(x, t));
            }
            case Constant ignored -> {
                return false;
            }
            default -> {
                return false;
            }
        }
    }
}
