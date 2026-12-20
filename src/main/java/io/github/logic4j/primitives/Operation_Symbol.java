package io.github.logic4j.primitives;

/**
 * A function (operation) symbol of a given arity.
 *
 * <p>The {@code arity} must be a non-negative integer, and the {@code symbol}
 * is subject to the constraints described by {@link Symbols} and must
 * additionally begin with an upper-case letter ({@code A}-{@code Z}), which
 * distinguishes it from a lower-case {@link Relation_Symbol}. An arity of
 * {@code 0} denotes a nullary operation, i.e. an {@link Individual_Constant};
 * the {@link io.github.logic4j.constructs.Operation} term additionally requires
 * a positive arity.</p>
 *
 * @param symbol the symbol's text
 * @param arity  the number of arguments the operation takes
 */
public record Operation_Symbol(String symbol, int arity) implements Primitive {

    public Operation_Symbol {
        Symbols.validate(symbol);
        if (arity < 0) {
            throw new IllegalArgumentException("arity must be a non-negative integer: " + arity);
        }
        char first = symbol.charAt(0);
        if (first < 'A' || first > 'Z') {
            throw new IllegalArgumentException(
                    "symbol must begin with an upper-case letter A-Z: " + symbol);
        }
    }
}
