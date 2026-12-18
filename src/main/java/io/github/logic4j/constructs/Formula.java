package io.github.logic4j.constructs;

/**
 * A formula of first-order logic.
 *
 * <p>This is a sealed interface: the complete set of implementations is fixed
 * and every one of them is an immutable {@code record}.</p>
 */
public sealed interface Formula
        permits Comparative_Formula,
                Relation,
                Logical_Formula,
                Existential_Formula,
                Formula_List {

    /**
     * @return this formula rendered as a symbol
     */
    String symbol();
}
