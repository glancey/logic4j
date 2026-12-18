package io.github.logic4j.primitives;

/**
 * A primitive building block of a first-order logic vocabulary.
 *
 * <p>This is a sealed interface: the complete set of implementations is fixed
 * and every one of them is an immutable {@code record}.</p>
 */
public sealed interface Primitive
        permits Individual_Variable,
                Logical_Symbol,
                Operation_Symbol,
                Individual_Constant,
                Relation_Symbol {
}
