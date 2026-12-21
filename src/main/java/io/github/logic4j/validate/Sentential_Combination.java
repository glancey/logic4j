package io.github.logic4j.validate;

import io.github.logic4j.constructs.Formula;
import io.github.logic4j.primitives.Logical_Symbol;
import java.util.List;

/**
 * A sentential combination: a non-empty list of formulas with a logical symbol
 * between each adjacent pair, so {@code n} formulas are joined by {@code n - 1}
 * connectives (e.g. {@code R ∧ S ∨ T}).
 *
 * @param formulas    the formulas, in order; at least one
 * @param connectives the logical symbols between them, one fewer than the
 *                    number of formulas
 */
public record Sentential_Combination(List<Formula> formulas, List<Logical_Symbol> connectives) {

    public Sentential_Combination {
        formulas = List.copyOf(formulas);
        connectives = List.copyOf(connectives);
        if (formulas.isEmpty()) {
            throw new IllegalArgumentException(
                    "a sentential combination needs at least one formula");
        }
        if (connectives.size() != formulas.size() - 1) {
            throw new IllegalArgumentException(
                    "a sentential combination of " + formulas.size() + " formula(s) needs "
                            + (formulas.size() - 1) + " connective(s), not "
                            + connectives.size());
        }
    }
}
