package io.github.logic4j.constructs;

import io.github.logic4j.Individual_Variable;

/**
 * A variable term, naming an {@link io.github.logic4j.primitives.Individual_Variable}.
 *
 * @param variable the underlying individual variable
 */
public record Variable(io.github.logic4j.primitives.Individual_Variable variable)
        implements Term, Individual_Variable {

    public Variable {
        if (variable == null) {
            throw new IllegalArgumentException("variable must not be null");
        }
    }

    /**
     * Creates a variable term directly from a symbol.
     *
     * @param symbol the variable's symbol (see {@link io.github.logic4j.primitives.Individual_Variable})
     */
    public Variable(String symbol) {
        this(new io.github.logic4j.primitives.Individual_Variable(symbol));
    }

    @Override
    public String symbol() {
        return variable.symbol();
    }
}
