package io.github.logic4j.constructs;

import io.github.logic4j.primitives.Relation_Symbol;
import java.util.stream.Collectors;

/**
 * A relation (predicate application) formula: a {@link Relation_Symbol} of
 * arity {@code m} applied to {@code m} argument {@link Term}s, rendered as
 * {@code relation(t1, ..., tm)}.
 *
 * <p>The relation's arity must be {@code > 0} (guaranteed by
 * {@link Relation_Symbol}) and the number of arguments must equal it.</p>
 *
 * @param relation  the relation symbol being applied
 * @param arguments the {@code m} argument terms
 */
public record Relation(Relation_Symbol relation, Term_List arguments) implements Formula {

    public Relation {
        if (relation == null) {
            throw new IllegalArgumentException("relation must not be null");
        }
        if (arguments == null) {
            throw new IllegalArgumentException("arguments must not be null");
        }
        if (arguments.terms().size() != relation.arity()) {
            throw new IllegalArgumentException(
                    "expected " + relation.arity() + " argument(s) but got "
                            + arguments.terms().size());
        }
    }

    @Override
    public String symbol() {
        return relation.symbol() + "("
                + arguments.terms().stream().map(Term::symbol).collect(Collectors.joining(", "))
                + ")";
    }
}
