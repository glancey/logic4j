package io.github.logic4j.primitives;

/**
 * A function (operation) symbol of a given arity.
 *
 * <p>The {@code arity} must be a non-negative integer. The {@code symbol} is a
 * single, caller-defined character (any Unicode code point, including those
 * outside the Basic Multilingual Plane) subject to the constraints described by
 * {@link Symbols}: it may not be whitespace, a comma, a {@link Logical_Symbol}
 * (the parentheses, connectives, quantifiers or {@code =}) or the
 * {@link Individual_Variable#PRIME} mark. An arity of {@code 0} denotes a
 * nullary operation, i.e. an {@link Individual_Constant}; the
 * {@link io.github.logic4j.constructs.Operation} term additionally requires a
 * positive arity.</p>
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
        if (symbol.codePointCount(0, symbol.length()) != 1) {
            throw new IllegalArgumentException(
                    "symbol must be a single character: " + symbol);
        }
        if (symbol.indexOf(',') >= 0) {
            throw new IllegalArgumentException(
                    "symbol must not be a comma: " + symbol);
        }
    }
}
