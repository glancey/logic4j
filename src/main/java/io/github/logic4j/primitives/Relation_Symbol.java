package io.github.logic4j.primitives;

/**
 * A relation (predicate) symbol of a given arity.
 *
 * <p>The {@code arity} must be a positive integer, and the {@code symbol} is
 * subject to the constraints described by {@link Symbols} and must additionally
 * begin with {@link #PREFIX}.</p>
 *
 * @param symbol the symbol's text
 * @param arity  the number of arguments the relation takes
 */
public record Relation_Symbol(String symbol, int arity) implements Primitive {

    /** The required prefix for every relation symbol. */
    public static final String PREFIX = "r_";

    public Relation_Symbol {
        Symbols.validate(symbol);
        if (arity <= 0) {
            throw new IllegalArgumentException("arity must be a positive integer: " + arity);
        }
        if (!symbol.startsWith(PREFIX)) {
            throw new IllegalArgumentException(
                    "symbol must begin with \"" + PREFIX + "\": " + symbol);
        }
    }
}
