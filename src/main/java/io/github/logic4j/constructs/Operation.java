package io.github.logic4j.constructs;

import io.github.logic4j.primitives.Operation_Symbol;
import java.util.stream.Collectors;

/**
 * An operation (function application) term: an {@link Operation_Symbol} of
 * arity {@code m} applied to {@code m} argument {@link Term}s, rendered as
 * {@code operator(t1, ..., tm)}.
 *
 * <p>The operator's arity must be {@code > 0} (an arity of {@code 0} denotes an
 * {@link io.github.logic4j.primitives.Individual_Constant}, not an operation)
 * and the number of arguments must equal it.</p>
 *
 * @param operator  the operation symbol being applied
 * @param arguments the {@code m} argument terms
 */
public record Operation(Operation_Symbol operator, Term_List arguments) implements Term {

    public Operation {
        if (operator == null) {
            throw new IllegalArgumentException("operator must not be null");
        }
        if (arguments == null) {
            throw new IllegalArgumentException("arguments must not be null");
        }
        if (operator.arity() <= 0) {
            throw new IllegalArgumentException(
                    "an operation's arity must be positive: " + operator.arity());
        }
        if (arguments.terms().size() != operator.arity()) {
            throw new IllegalArgumentException(
                    "expected " + operator.arity() + " argument(s) but got "
                            + arguments.terms().size());
        }
    }

    @Override
    public String symbol() {
        return operator.symbol() + "("
                + arguments.terms().stream().map(Term::symbol).collect(Collectors.joining(", "))
                + ")";
    }
}
