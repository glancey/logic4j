package io.github.logic4j.primitives;

/**
 * A relation (predicate) symbol of a given arity.
 *
 * <p>The {@code arity} must be a positive integer, and the {@code symbol} is
 * subject to the constraints described by {@link Symbols} and must additionally
 * begin with a lower-case letter ({@code a}-{@code z}), which distinguishes it
 * from an upper-case {@link Operation_Symbol}.</p>
 *
 * @param symbol the symbol's text
 * @param arity  the number of arguments the relation takes
 */
public record Relation_Symbol(String symbol, int arity) implements Primitive {

    public Relation_Symbol {
        Symbols.validate(symbol);
        if (arity <= 0) {
            throw new IllegalArgumentException("arity must be a positive integer: " + arity);
        }
        char first = symbol.charAt(0);
        if (first < 'a' || first > 'z') {
            throw new IllegalArgumentException(
                    "symbol must begin with a lower-case letter a-z: " + symbol);
        }
    }
}
