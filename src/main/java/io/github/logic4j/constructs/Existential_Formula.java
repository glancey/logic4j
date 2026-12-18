package io.github.logic4j.constructs;

import io.github.logic4j.primitives.Logical_Symbol;

/**
 * A quantified formula: a {@link Logical_Symbol} quantifier binding a
 * {@link Variable} over a {@link Formula}, rendered as
 * {@code (quantifier formula variable)}.
 *
 * <p>The quantifier must be either {@link Logical_Symbol#FOR_EACH FOR_EACH}
 * or {@link Logical_Symbol#EXISTS EXISTS}.</p>
 *
 * @param formula    the quantified formula
 * @param variable   the bound variable
 * @param quantifier the quantifying logical symbol
 */
public record Existential_Formula(Formula formula, Variable variable, Logical_Symbol quantifier)
        implements Formula {

    private static final String QUANTIFIERS = ""
            + Logical_Symbol.FOR_EACH + Logical_Symbol.EXISTS;

    public Existential_Formula {
        if (formula == null) {
            throw new IllegalArgumentException("formula must not be null");
        }
        if (variable == null) {
            throw new IllegalArgumentException("variable must not be null");
        }
        if (quantifier == null) {
            throw new IllegalArgumentException("quantifier must not be null");
        }
        if (QUANTIFIERS.indexOf(quantifier.symbol()) < 0) {
            throw new IllegalArgumentException(
                    "quantifier must be one of \"" + QUANTIFIERS + "\": " + quantifier.symbol());
        }
    }

    @Override
    public String symbol() {
        return "(" + quantifier.symbol() + formula.symbol() + variable.symbol() + ")";
    }
}
