package io.github.logic4j.parse;

import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.primitives.Operation_Symbol;
import io.github.logic4j.primitives.Relation_Symbol;
import java.util.ArrayList;
import java.util.List;

/**
 * Checks and builds terms and formulas over the fixed {@link Signature} the
 * application recognises. This is plain logic with no web dependency; callers
 * (such as the web layer) adapt its {@link Result}s to their own transport.
 */
public final class Parse {

    /**
     * The outcome of a parse or build.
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
     * Parses and signature-validates {@code input} into a {@link Formula}.
     *
     * @throws ParseException           if the input is not well-formed
     * @throws IllegalArgumentException if it uses an undefined symbol or is a term
     */
    public static Formula parseFormula(String input) {
        Object node = ConstructParser.parse(input, Signature::isRelationName);
        Signature.validate(node);
        if (node instanceof Formula formula) {
            return formula;
        }
        throw new IllegalArgumentException(
                "input is a term, not a formula: " + ((Term) node).symbol());
    }

    /**
     * Parses and signature-validates {@code input} into a term or formula.
     *
     * @return the parsed {@link Term} or {@link Formula}
     * @throws ParseException           if the input is not well-formed
     * @throws IllegalArgumentException if it uses an undefined or wrong-arity symbol
     */
    public static Object parseConstruct(String input) {
        Object node = ConstructParser.parse(input, Signature::isRelationName);
        Signature.validate(node);
        return node;
    }

    /** Parses the given text into a signature-valid term or formula. */
    public static Result parse(String input) {
        try {
            Object node = ConstructParser.parse(input, Signature::isRelationName);
            Signature.validate(node);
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

    /**
     * Builds a constant, operation or relation from the signature.
     *
     * @param kind   {@code "constant"}, {@code "operation"} or {@code "relation"}
     * @param symbol the operation/relation/constant symbol
     * @param args   the argument terms, each a term string parsed in turn
     */
    public static Result build(String kind, String symbol, List<String> args) {
        try {
            String normalised = kind == null ? "" : kind.trim().toLowerCase();
            return switch (normalised) {
                case "constant" -> validated("term", new Constant(symbol));
                case "operation" -> {
                    Term_List arguments = arguments(args);
                    yield validated("term", new Operation(
                            new Operation_Symbol(symbol, arguments.terms().size()), arguments));
                }
                case "relation" -> {
                    Term_List arguments = arguments(args);
                    yield validated("formula", new Relation(
                            new Relation_Symbol(symbol, arguments.terms().size()), arguments));
                }
                default -> Result.error("unknown kind: " + kind);
            };
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return Result.error("argument: " + e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    /** Checks the construct against the signature, then reports it. */
    private static Result validated(String kind, Object node) {
        Signature.validate(node);
        String symbol = node instanceof Formula formula ? formula.symbol() : ((Term) node).symbol();
        return Result.ok(kind, node, symbol);
    }

    /** Parses each argument string into a signature-valid {@link Term}, in order. */
    private static Term_List arguments(List<String> args) {
        List<Term> terms = new ArrayList<>();
        if (args != null) {
            for (String arg : args) {
                Object node = ConstructParser.parse(arg, Signature::isRelationName);
                if (!(node instanceof Term term)) {
                    throw new IllegalArgumentException("argument must be a term, not a formula: " + arg);
                }
                Signature.validate(term);
                terms.add(term);
            }
        }
        return new Term_List(terms);
    }
}
