package io.github.logic4j.validate;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.primitives.Logical_Symbol;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates the truth value of a well-formed formula, reported as the char
 * {@link #TRUE} or {@link #FALSE}.
 *
 * <p>Atomic formulas carry no truth value of their own: a
 * {@link Comparative_Formula} is given one by a caller-supplied assignment.
 * Compound formulas are then evaluated from their parts:</p>
 * <ul>
 *   <li><strong>{@code ~}</strong> (negation) — {@code ~R} is {@link #FALSE}
 *       when {@code R} is {@link #TRUE}, and {@link #TRUE} when {@code R} is
 *       {@link #FALSE}.</li>
 * </ul>
 */
public final class Validator {

    /** The truth value "true". */
    public static final char TRUE = 'T';

    /** The truth value "false". */
    public static final char FALSE = 'F';

    private Validator() {
    }

    /**
     * A sentence: a non-empty list of formulas with a logical symbol between each
     * adjacent pair, so {@code n} formulas are joined by {@code n - 1}
     * connectives (e.g. {@code R ∧ S ∨ T}).
     *
     * @param formulas    the formulas, in order; at least one
     * @param connectives the logical symbols between them, one fewer than the
     *                    number of formulas
     */
    public record Sentence(List<Formula> formulas, List<Logical_Symbol> connectives) {

        public Sentence {
            formulas = List.copyOf(formulas);
            connectives = List.copyOf(connectives);
            if (formulas.isEmpty()) {
                throw new IllegalArgumentException("a sentence needs at least one formula");
            }
            if (connectives.size() != formulas.size() - 1) {
                throw new IllegalArgumentException(
                        "a sentence of " + formulas.size() + " formula(s) needs "
                                + (formulas.size() - 1) + " connective(s), not "
                                + connectives.size());
            }
        }
    }

    /**
     * Evaluates the truth value of {@code formula}.
     *
     * @param formula    the formula to evaluate
     * @param assignment the truth value ({@link #TRUE} or {@link #FALSE}) given
     *                   to each atomic (comparative) formula
     * @return {@link #TRUE} or {@link #FALSE}
     * @throws IllegalArgumentException if a truth rule is not defined for part of
     *     the formula, or an atomic formula has no assigned truth value
     */
    public static char evaluate(Formula formula, Map<Formula, Character> assignment) {
        switch (formula) {
            case Comparative_Formula comparative -> {
                return assigned(comparative, assignment);
            }
            case Logical_Formula logical when logical.connective().symbol() == Logical_Symbol.NOT -> {
                return negate(evaluate(logical.left(), assignment));
            }
            case Logical_Formula logical -> {
                char k = evaluate(logical.left(), assignment);
                char l = evaluate(logical.right(), assignment);
                return connective(logical.connective().symbol(), k, l);
            }
            case null -> throw new IllegalArgumentException("formula must not be null");
            default -> throw new IllegalArgumentException(
                    "no truth rule defined for " + formula.getClass().getSimpleName()
                            + ": " + formula.symbol());
        }
    }

    /**
     * Evaluates a {@link Sentence} by folding its formulas left-to-right with the
     * connective between each adjacent pair. Each constituent formula takes its
     * truth value directly from the assignment.
     *
     * @param sentence   the sentence to evaluate
     * @param assignment the truth value given to each constituent formula
     * @return {@link #TRUE} or {@link #FALSE}
     */
    public static char evaluate(Sentence sentence, Map<Formula, Character> assignment) {
        List<Formula> formulas = sentence.formulas();
        List<Logical_Symbol> connectives = sentence.connectives();
        char value = assigned(formulas.get(0), assignment);
        for (int i = 0; i < connectives.size(); i++) {
            char next = assigned(formulas.get(i + 1), assignment);
            value = connective(connectives.get(i).symbol(), value, next);
        }
        return value;
    }

    /**
     * Reports whether {@code sentence} is a tautology: whether it evaluates to
     * {@link #TRUE} under every assignment of {@link #TRUE}/{@link #FALSE} to its
     * distinct constituent formulas.
     *
     * @param sentence the sentence to test
     * @return {@code true} if the sentence is true under all assignments
     */
    public static boolean isTautology(Sentence sentence) {
        List<Formula> atoms = sentence.formulas().stream().distinct().toList();
        int combinations = 1 << atoms.size();
        for (int mask = 0; mask < combinations; mask++) {
            Map<Formula, Character> assignment = new HashMap<>();
            for (int i = 0; i < atoms.size(); i++) {
                assignment.put(atoms.get(i), (mask & (1 << i)) != 0 ? TRUE : FALSE);
            }
            if (evaluate(sentence, assignment) != TRUE) {
                return false;
            }
        }
        return true;
    }

    /** @return the truth value assigned to {@code atom}, or a failure if none. */
    private static char assigned(Formula atom, Map<Formula, Character> assignment) {
        Character value = assignment == null ? null : assignment.get(atom);
        if (value == null) {
            throw new IllegalArgumentException("no truth value assigned for " + atom.symbol());
        }
        if (value != TRUE && value != FALSE) {
            throw new IllegalArgumentException(
                    "truth value must be '" + TRUE + "' or '" + FALSE + "': " + value);
        }
        return value;
    }

    /** @return {@link #FALSE} for {@link #TRUE} and {@link #TRUE} for {@link #FALSE}. */
    private static char negate(char value) {
        return value == TRUE ? FALSE : TRUE;
    }

    /**
     * Applies a binary connective to the truth values {@code k} (left) and
     * {@code l} (right).
     *
     * <ul>
     *   <li>{@code ∨} is true unless both sides are false;</li>
     *   <li>{@code ∧} is true only when both sides are true;</li>
     *   <li>{@code →} is false only when a true side implies a false one;</li>
     *   <li>{@code ↔} is true when both sides agree.</li>
     * </ul>
     */
    private static char connective(char symbol, char k, char l) {
        boolean left = k == TRUE;
        boolean right = l == TRUE;
        boolean result = switch (symbol) {
            case Logical_Symbol.OR -> left || right;
            case Logical_Symbol.AND -> left && right;
            case Logical_Symbol.IF -> !left || right;
            case Logical_Symbol.IFF -> left == right;
            default -> throw new IllegalArgumentException("not a binary connective: " + symbol);
        };
        return result ? TRUE : FALSE;
    }
}
