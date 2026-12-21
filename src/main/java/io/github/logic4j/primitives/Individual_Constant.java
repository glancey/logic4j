package io.github.logic4j.primitives;

/**
 * An individual constant naming a fixed element of the domain of discourse.
 *
 * <p>A constant is just an {@link Operation_Symbol} of arity {@code 0}: a
 * nullary operation. Its {@code symbol} is therefore a single character subject
 * to the constraints described by {@link Operation_Symbol}.</p>
 *
 * @param operation the underlying nullary operation symbol
 */
public record Individual_Constant(Operation_Symbol operation)
        implements Primitive, io.github.logic4j.Individual_Constant {

    public Individual_Constant {
        if (operation == null) {
            throw new IllegalArgumentException("operation must not be null");
        }
        if (operation.arity() != 0) {
            throw new IllegalArgumentException(
                    "an individual constant is a nullary operation: arity must be 0 but was "
                            + operation.arity());
        }
    }

    /**
     * Creates a constant directly from a symbol.
     *
     * @param symbol the constant's symbol (see {@link Operation_Symbol})
     */
    public Individual_Constant(String symbol) {
        this(new Operation_Symbol(symbol, 0));
    }

    /**
     * @return the constant's symbol
     */
    public String symbol() {
        return operation.symbol();
    }

    /**
     * @return the arity of an individual constant, which is always {@code 0}
     */
    public int arity() {
        return operation.arity();
    }
}
