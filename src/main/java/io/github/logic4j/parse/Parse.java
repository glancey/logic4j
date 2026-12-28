package io.github.logic4j.parse;

import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Term;

/**
 * Checks and builds terms and formulas for structural well-formedness, with no
 * fixed signature: a {@code name(...)} application is told to be a relation from
 * an operation by its first letter (lower-case is a relation), and no symbol
 * membership or arity check is applied. This is plain logic with no web
 * dependency; callers (such as the web layer) adapt its {@link Result}s to their
 * own transport.
 */
public final class Parse {

    /**
     * The outcome of a parse.
     *
     * @param valid  whether the input was a well-formed term or formula
     * @param kind   {@code "term"} or {@code "formula"} when valid, otherwise {@code null}
     * @param type   the specific construct type (e.g. {@code Comparative_Formula}) when valid
     * @param symbol the normalised rendering of the construct when valid
     * @param error  the error message when invalid, otherwise {@code null}
     */
    public record Result(boolean valid, String kind, String type, String symbol, String error) {

        static Result ok(String kind, Object node, String symbol) {
            return new Result(true, kind, node.getClass().getSimpleName(), symbol, null);
        }

        static Result error(String message) {
            return new Result(false, null, null, null, message);
        }
    }

    private Parse() {
    }

    /**
     * Parses {@code input} into a {@link Formula}, checking structural
     * well-formedness only (no signature).
     *
     * @throws ParseException           if the input is not well-formed
     * @throws IllegalArgumentException if it is a term rather than a formula
     */
    public static Formula parseFormula(String input) {
        Object node = ConstructParser.parse(input);
        if (node instanceof Formula formula) {
            return formula;
        }
        throw new IllegalArgumentException(
                "input is a term, not a formula: " + ((Term) node).symbol());
    }

    /**
     * Parses {@code input} for structural well-formedness, reporting the outcome
     * as a {@link Result}. Accepts arbitrary predicate and constant names (and any
     * number of them); constant and operation symbols must be a single character,
     * as the logic model requires.
     */
    public static Result wellFormed(String input) {
        try {
            Object node = ConstructParser.parse(input);
            if (node instanceof Formula formula) {
                return Result.ok("formula", node, formula.symbol());
            }
            Term term = (Term) node;
            return Result.ok("term", node, term.symbol());
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return Result.error(e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }
}
