package io.github.logic4j.constructs;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A list of formulas.
 *
 * @param formulas the formulas in this list
 */
public record Formula_List(List<Formula> formulas) implements Formula {

    public Formula_List {
        formulas = List.copyOf(formulas);
    }

    /**
     * @return the formulas rendered as a space-separated list
     */
    @Override
    public String symbol() {
        return formulas.stream().map(Formula::symbol).collect(Collectors.joining(" "));
    }
}
