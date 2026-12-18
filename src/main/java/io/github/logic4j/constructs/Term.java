package io.github.logic4j.constructs;

/**
 * A term of first-order logic.
 *
 * <p>This is a sealed interface: the complete set of implementations is fixed
 * and every one of them is an immutable {@code record}.</p>
 */
public sealed interface Term
        permits Variable,
                Operation,
                Constant,
                Term_List {

    /**
     * @return this term rendered as a symbol
     */
    String symbol();
}
