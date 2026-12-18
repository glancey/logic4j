package io.github.logic4j.primitives;

/**
 * An individual constant naming a fixed element of the domain of discourse.
 *
 * <p>A constant is a nullary operation: its {@link #arity()} is always {@code 0}.
 * Its {@code symbol} is subject to the constraints described by {@link Symbols}.</p>
 *
 * @param symbol the constant's symbol
 */
public record Individual_Constant(String symbol)
        implements Primitive, io.github.logic4j.Individual_Constant {

    public Individual_Constant {
        Symbols.validate(symbol);
    }

    /**
     * @return the arity of an individual constant, which is always {@code 0}
     */
    public int arity() {
        return 0;
    }
}
