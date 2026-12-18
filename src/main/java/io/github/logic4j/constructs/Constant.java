package io.github.logic4j.constructs;

import io.github.logic4j.Individual_Constant;

/**
 * A constant term, naming an {@link io.github.logic4j.primitives.Individual_Constant}.
 *
 * @param constant the underlying individual constant
 */
public record Constant(io.github.logic4j.primitives.Individual_Constant constant)
        implements Term, Individual_Constant {

    public Constant {
        if (constant == null) {
            throw new IllegalArgumentException("constant must not be null");
        }
    }

    /**
     * Creates a constant term directly from a symbol.
     *
     * @param symbol the constant's symbol (see {@link io.github.logic4j.primitives.Individual_Constant})
     */
    public Constant(String symbol) {
        this(new io.github.logic4j.primitives.Individual_Constant(symbol));
    }

    @Override
    public String symbol() {
        return constant.symbol();
    }
}
