package io.github.logic4j.validate;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.primitives.Logical_Symbol;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates the truth value of a well-formed formula, reported as the char
 * {@link #TRUE} or {@link #FALSE}.
 *
 * <p>Atomic formulas carry no truth value of their own: a
 * {@link Comparative_Formula} or {@link Relation} is given one by a
 * caller-supplied assignment. Compound formulas are then evaluated from their
 * parts:</p>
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
     *                   to each atomic (comparative or relation) formula
     * @return {@link #TRUE} or {@link #FALSE}
     * @throws IllegalArgumentException if a truth rule is not defined for part of
     *     the formula, or an atomic formula has no assigned truth value
     */
    public static char evaluate(Formula formula, Map<Formula, Character> assignment) {
        switch (formula) {
            case Comparative_Formula comparative -> {
                return assigned(comparative, assignment);
            }
            case Relation relation -> {
                return assigned(relation, assignment);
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

    /**
     * Reports whether {@code formula} is a tautology: whether it evaluates to
     * {@link #TRUE} under every assignment of {@link #TRUE}/{@link #FALSE} to its
     * distinct atomic (comparative or relation) sub-formulas.
     *
     * @param formula the formula to test
     * @return {@code true} if the formula is true under all assignments
     * @throws IllegalArgumentException if a truth rule is not defined for part of
     *     the formula (e.g. a quantifier)
     */
    public static boolean isTautology(Formula formula) {
        List<Formula> atoms = new ArrayList<>();
        collectAtoms(formula, atoms);
        int combinations = 1 << atoms.size();
        for (int mask = 0; mask < combinations; mask++) {
            Map<Formula, Character> assignment = new HashMap<>();
            for (int i = 0; i < atoms.size(); i++) {
                assignment.put(atoms.get(i), (mask & (1 << i)) != 0 ? TRUE : FALSE);
            }
            if (evaluate(formula, assignment) != TRUE) {
                return false;
            }
        }
        return true;
    }

    /**
     * A truth table for a formula: the symbols of its distinct atomic
     * sub-formulas, and one row per assignment giving those atoms' values and
     * the resulting truth value of the formula.
     *
     * @param atoms the atomic sub-formula symbols, column order
     * @param rows  the rows, one per assignment
     */
    public record TruthTable(List<String> atoms, List<Row> rows) {

        /**
         * One row of a {@link TruthTable}.
         *
         * @param values the truth value of each atom, in {@link #atoms} order
         * @param result the resulting truth value of the whole formula
         */
        public record Row(List<Character> values, char result) {
        }
    }

    /**
     * Builds the truth table of {@code formula} over its distinct atomic
     * sub-formulas, with rows running from all-{@link #TRUE} to all-{@link #FALSE}.
     *
     * @param formula the formula to tabulate
     * @return the truth table
     * @throws IllegalArgumentException if a truth rule is not defined for part of
     *     the formula (e.g. a quantifier)
     */
    public static TruthTable truthTable(Formula formula) {
        List<Formula> atoms = new ArrayList<>();
        collectAtoms(formula, atoms);
        int n = atoms.size();
        List<TruthTable.Row> rows = new ArrayList<>();
        for (int mask = 0; mask < (1 << n); mask++) {
            Map<Formula, Character> assignment = new HashMap<>();
            List<Character> values = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                // first atom is the most significant bit; bit 0 is TRUE, so the
                // first row is all-TRUE and the last all-FALSE
                char value = ((mask >> (n - 1 - i)) & 1) == 0 ? TRUE : FALSE;
                assignment.put(atoms.get(i), value);
                values.add(value);
            }
            rows.add(new TruthTable.Row(values, evaluate(formula, assignment)));
        }
        return new TruthTable(atoms.stream().map(Formula::symbol).toList(), rows);
    }

    /** Collects the distinct comparative and relation sub-formulas, in order. */
    private static void collectAtoms(Formula formula, List<Formula> atoms) {
        switch (formula) {
            case Comparative_Formula comparative -> {
                if (!atoms.contains(comparative)) {
                    atoms.add(comparative);
                }
            }
            case Relation relation -> {
                if (!atoms.contains(relation)) {
                    atoms.add(relation);
                }
            }
            case Logical_Formula logical -> {
                collectAtoms(logical.left(), atoms);
                if (logical.right() != null) {
                    collectAtoms(logical.right(), atoms);
                }
            }
            default -> { }
        }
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
