package io.github.logic4j.primitives;

/**
 * A relation (predicate) symbol of a given arity.
 *
 * <p>The {@code arity} must be a positive integer (a relation takes at least one
 * argument). The {@code symbol} is a caller-defined, non-blank {@link String}
 * subject to the constraints described by {@link Symbols}: it may not be
 * whitespace, a comma, a {@link Logical_Symbol} (the parentheses, connectives,
 * quantifiers or {@code =}) or contain the {@link Individual_Variable#PRIME}
 * mark. Unlike an {@link Operation_Symbol} it may be more than one character
 * long.</p>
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
        if (symbol.indexOf(',') >= 0) {
            throw new IllegalArgumentException(
                    "symbol must not be a comma: " + symbol);
        }
    }
}
