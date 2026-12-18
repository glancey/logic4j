package io.github.logic4j.constructs;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A list of terms.
 *
 * @param terms the terms in the list
 */
public record Term_List(List<Term> terms) implements Term {

    public Term_List {
        terms = List.copyOf(terms);
    }

    /**
     * @return the terms rendered as a space-separated list
     */
    @Override
    public String symbol() {
        return terms.stream().map(Term::symbol).collect(Collectors.joining(" "));
    }
}
