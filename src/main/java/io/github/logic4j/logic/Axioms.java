package io.github.logic4j.logic;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Formula_List;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.constructs.Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import io.github.logic4j.validate.Sentence;
import io.github.logic4j.validate.Validator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The axioms of logic: the formulas taken as true without proof, from which
 * theorems are derived.
 *
 * <p>Throughout, {@code F1} and {@code F2} are arbitrary formulas, {@code x} an
 * arbitrary variable and {@code S} an arbitrary term.</p>
 */
public final class Axioms {

    private Axioms() {
    }

    /**
     * Reports whether {@code f1} is an axiom.
     *
     * <ul>
     *   <li>{@code F1} is an axiom if {@code F1} is a tautology.</li>
     *   <li>{@code (∃xF1) ↔ ~(∀x~F1)} is an axiom.</li>
     *   <li>{@code (∀xF1) → F2} is an axiom when {@code F2} is {@code F1} with
     *       every free occurrence of {@code x} replaced by a term {@code S} that
     *       is free for {@code x} in {@code F1}.</li>
     *   <li>{@code ∀x(F1 → F2) → (F1 → ∀xF2)} is an axiom provided {@code x} does
     *       not occur free in {@code F1}.</li>
     *   <li>{@code Y = Y} is an axiom, for any term {@code Y}.</li>
     *   <li>{@code (S = T) → (F1 = F2)} is an axiom when {@code F2} is {@code F1}
     *       with one or more occurrences of the term {@code S} replaced
     *       simultaneously by {@code T}, provided no replaced occurrence lies
     *       within the scope of a quantifier binding a variable of {@code S}
     *       (nor of {@code T} in {@code F2}). Here {@code F1 = F2} is the
     *       biconditional {@code F1 ↔ F2} of formulas.</li>
     * </ul>
     *
     * @param f1 an arbitrary formula
     * @return {@code true} if {@code f1} is an axiom
     */
    public static boolean isAxiom(Formula f1) {
        return isTautology(f1) || isExistentialDefinition(f1) || isUniversalInstantiation(f1)
                || isUniversalDistribution(f1) || isReflexivity(f1)
                || isEqualitySubstitution(f1);
    }

    /**
     * Builds the axiom {@code (∃xF1) ↔ ~(∀x~F1)} defining the existential
     * quantifier in terms of the universal one.
     *
     * @param x  an arbitrary variable
     * @param f1 an arbitrary formula
     * @return the axiom formula
     */
    public static Formula existentialDefinition(Variable x, Formula f1) {
        Formula exists = new Existential_Formula(x, f1, Logical_Symbol.exists());
        Formula notF1 = new Logical_Formula(Logical_Symbol.not(), f1);
        Formula forEachNot = new Existential_Formula(x, notF1, Logical_Symbol.forEach());
        Formula notForEachNot = new Logical_Formula(Logical_Symbol.not(), forEachNot);
        return new Logical_Formula(exists, Logical_Symbol.iff(), notForEachNot);
    }

    /**
     * Builds the universal-instantiation axiom {@code (∀xF1) → F2}, where
     * {@code F2} is {@code F1} with every free occurrence of {@code x} replaced
     * by {@code s}.
     *
     * @param x  an arbitrary variable
     * @param f1 an arbitrary formula
     * @param s  the term to substitute, which must be free for {@code x} in
     *           {@code f1}
     * @return the axiom formula
     * @throws IllegalArgumentException if {@code s} is not free for {@code x} in
     *     {@code f1} (the substitution would capture a variable of {@code s})
     */
    public static Formula universalInstantiation(Variable x, Formula f1, Term s) {
        if (!isFreeFor(s, x, f1)) {
            throw new IllegalArgumentException("term is not free for " + x.symbol()
                    + " in the formula: a free occurrence lies within the scope of a quantifier"
                    + " on a variable of the term");
        }
        Formula forEach = new Existential_Formula(x, f1, Logical_Symbol.forEach());
        return new Logical_Formula(forEach, Logical_Symbol.implies(), substitute(f1, x, s));
    }

    /**
     * Builds the distribution axiom {@code ∀x(F1 → F2) → (F1 → ∀xF2)}.
     *
     * @param x  an arbitrary variable, which must not occur free in {@code f1}
     * @param f1 an arbitrary formula
     * @param f2 an arbitrary formula
     * @return the axiom formula
     * @throws IllegalArgumentException if {@code x} occurs free in {@code f1}
     */
    public static Formula universalDistribution(Variable x, Formula f1, Formula f2) {
        if (Sentence.isFreeOccurrence(x, f1)) {
            throw new IllegalArgumentException(x.symbol() + " occurs free in F1");
        }
        return distribution(x, f1, f2);
    }

    /**
     * Builds the reflexivity axiom {@code Y = Y}.
     *
     * @param y an arbitrary term
     * @return the axiom formula
     */
    public static Formula reflexivity(Term y) {
        return new Comparative_Formula(y, y);
    }

    /**
     * Builds the equality-substitution axiom {@code (S = T) → (F1 ↔ F2)}, where
     * {@code F2} is the formula {@code f1} with <em>every</em> occurrence of the
     * term {@code s} replaced by {@code t}.
     *
     * @param s  an arbitrary term
     * @param t  an arbitrary term
     * @param f1 an arbitrary formula, in which {@code s} must occur at least once
     * @return the axiom formula
     * @throws IllegalArgumentException if {@code s} does not occur in {@code f1},
     *     or an occurrence lies within the scope of a quantifier binding a
     *     variable of {@code s} or {@code t}
     */
    public static Formula equalitySubstitution(Term s, Term t, Formula f1) {
        Replacement replacement = new Replacement(s, t);
        Formula f2 = replacement.replace(f1, new HashSet<>());
        if (replacement.count == 0) {
            throw new IllegalArgumentException("S does not occur in F1");
        }
        Formula equality = new Comparative_Formula(s, t);
        return new Logical_Formula(equality, Logical_Symbol.implies(),
                new Logical_Formula(f1, Logical_Symbol.iff(), f2));
    }

    private static Formula distribution(Variable x, Formula f1, Formula f2) {
        Formula implication = new Logical_Formula(f1, Logical_Symbol.implies(), f2);
        Formula forEachImplication = new Existential_Formula(x, implication, Logical_Symbol.forEach());
        Formula forEachF2 = new Existential_Formula(x, f2, Logical_Symbol.forEach());
        Formula consequent = new Logical_Formula(f1, Logical_Symbol.implies(), forEachF2);
        return new Logical_Formula(forEachImplication, Logical_Symbol.implies(), consequent);
    }

    // --- recognition -------------------------------------------------------

    /** @return whether {@code f} matches the schema {@code (∃xF1) ↔ ~(∀x~F1)}. */
    private static boolean isExistentialDefinition(Formula f) {
        if (f instanceof Logical_Formula iff
                && iff.connective().symbol() == Logical_Symbol.IFF
                && iff.left() instanceof Existential_Formula exists
                && exists.quantifier().symbol() == Logical_Symbol.EXISTS) {
            return f.equals(existentialDefinition(exists.variable(), exists.formula()));
        }
        return false;
    }

    /** @return whether {@code f} matches the schema {@code Y = Y} for any term {@code Y}. */
    private static boolean isReflexivity(Formula f) {
        return f instanceof Comparative_Formula c && c.left().equals(c.right());
    }

    /** @return whether {@code f} matches {@code (S = T) → (F1 ↔ F2)}. */
    private static boolean isEqualitySubstitution(Formula f) {
        if (f instanceof Logical_Formula implication
                && implication.connective().symbol() == Logical_Symbol.IF
                && implication.left() instanceof Comparative_Formula equality
                && implication.right() instanceof Logical_Formula iff
                && iff.connective().symbol() == Logical_Symbol.IFF) {
            Substitution match = new Substitution(equality.left(), equality.right());
            return match.matches(iff.left(), iff.right(), new HashSet<>()) && match.count >= 1;
        }
        return false;
    }

    /** @return whether {@code f} matches {@code ∀x(F1 → F2) → (F1 → ∀xF2)}. */
    private static boolean isUniversalDistribution(Formula f) {
        if (f instanceof Logical_Formula outer
                && outer.connective().symbol() == Logical_Symbol.IF
                && outer.left() instanceof Existential_Formula forEach
                && forEach.quantifier().symbol() == Logical_Symbol.FOR_EACH
                && forEach.formula() instanceof Logical_Formula inner
                && inner.connective().symbol() == Logical_Symbol.IF) {
            Variable x = forEach.variable();
            Formula f1 = inner.left();
            Formula f2 = inner.right();
            return !Sentence.isFreeOccurrence(x, f1) && f.equals(distribution(x, f1, f2));
        }
        return false;
    }

    /** @return whether {@code f} matches the schema {@code (∀xF1) → F2}. */
    private static boolean isUniversalInstantiation(Formula f) {
        if (!(f instanceof Logical_Formula implication)
                || implication.connective().symbol() != Logical_Symbol.IF
                || !(implication.left() instanceof Existential_Formula forEach)
                || forEach.quantifier().symbol() != Logical_Symbol.FOR_EACH) {
            return false;
        }
        Variable x = forEach.variable();
        Formula f1 = forEach.formula();
        Formula f2 = implication.right();
        List<Term> substituted = new ArrayList<>();
        if (!collect(f1, f2, x, false, substituted)) {
            return false;
        }
        if (substituted.isEmpty()) {
            // x does not occur free in F1; any S leaves F1 unchanged, so F2 = F1
            return f1.equals(f2);
        }
        Term s = substituted.get(0);
        if (!substituted.stream().allMatch(s::equals)) {
            return false;
        }
        return isFreeFor(s, x, f1) && substitute(f1, x, s).equals(f2);
    }

    /**
     * Walks {@code f1} against {@code f2} in parallel, recording into
     * {@code substituted} the term appearing in {@code f2} at each free
     * occurrence of {@code x} in {@code f1}, and requiring they match elsewhere.
     *
     * @param bound whether we are inside the scope of a quantifier over {@code x}
     * @return {@code false} if the two differ other than by that substitution
     */
    private static boolean collect(Formula f1, Formula f2, Variable x, boolean bound,
                                   List<Term> substituted) {
        switch (f1) {
            case Comparative_Formula a -> {
                return f2 instanceof Comparative_Formula b
                        && collect(a.left(), b.left(), x, bound, substituted)
                        && collect(a.right(), b.right(), x, bound, substituted);
            }
            case Relation a -> {
                return f2 instanceof Relation b && a.relation().equals(b.relation())
                        && collect(a.arguments(), b.arguments(), x, bound, substituted);
            }
            case Logical_Formula a -> {
                if (!(f2 instanceof Logical_Formula b) || !a.connective().equals(b.connective())
                        || !collect(a.left(), b.left(), x, bound, substituted)) {
                    return false;
                }
                if (a.right() == null || b.right() == null) {
                    return a.right() == null && b.right() == null;
                }
                return collect(a.right(), b.right(), x, bound, substituted);
            }
            case Existential_Formula a -> {
                return f2 instanceof Existential_Formula b && a.quantifier().equals(b.quantifier())
                        && a.variable().equals(b.variable())
                        && collect(a.formula(), b.formula(), x, bound || a.variable().equals(x),
                                substituted);
            }
            case Formula_List a -> {
                if (!(f2 instanceof Formula_List b)
                        || a.formulas().size() != b.formulas().size()) {
                    return false;
                }
                for (int i = 0; i < a.formulas().size(); i++) {
                    if (!collect(a.formulas().get(i), b.formulas().get(i), x, bound, substituted)) {
                        return false;
                    }
                }
                return true;
            }
            default -> {
                return f1.equals(f2);
            }
        }
    }

    /** Parallel walk at term level; see {@link #collect(Formula, Formula, Variable, boolean, List)}. */
    private static boolean collect(Term t1, Term t2, Variable x, boolean bound,
                                   List<Term> substituted) {
        if (!bound && t1 instanceof Variable v && v.equals(x)) {
            substituted.add(t2);
            return true;
        }
        switch (t1) {
            case Operation a -> {
                return t2 instanceof Operation b && a.operator().equals(b.operator())
                        && collect(a.arguments(), b.arguments(), x, bound, substituted);
            }
            case Term_List a -> {
                if (!(t2 instanceof Term_List b) || a.terms().size() != b.terms().size()) {
                    return false;
                }
                for (int i = 0; i < a.terms().size(); i++) {
                    if (!collect(a.terms().get(i), b.terms().get(i), x, bound, substituted)) {
                        return false;
                    }
                }
                return true;
            }
            default -> {
                return t1.equals(t2);
            }
        }
    }

    // --- substitution ------------------------------------------------------

    /** @return {@code f} with every free occurrence of {@code x} replaced by {@code s}. */
    private static Formula substitute(Formula f, Variable x, Term s) {
        switch (f) {
            case Comparative_Formula c -> {
                return new Comparative_Formula(substitute(c.left(), x, s), substitute(c.right(), x, s));
            }
            case Relation r -> {
                return new Relation(r.relation(), (Term_List) substitute(r.arguments(), x, s));
            }
            case Logical_Formula l -> {
                Formula left = substitute(l.left(), x, s);
                return l.right() == null
                        ? new Logical_Formula(l.connective(), left)
                        : new Logical_Formula(left, l.connective(), substitute(l.right(), x, s));
            }
            case Existential_Formula q -> {
                // a quantifier over x binds it, so x is not free inside
                return q.variable().equals(x) ? q
                        : new Existential_Formula(q.variable(), substitute(q.formula(), x, s),
                                q.quantifier());
            }
            case Formula_List list -> {
                return new Formula_List(list.formulas().stream()
                        .map(g -> substitute(g, x, s)).toList());
            }
            default -> {
                return f;
            }
        }
    }

    private static Term substitute(Term t, Variable x, Term s) {
        switch (t) {
            case Variable v -> {
                return v.equals(x) ? s : v;
            }
            case Operation op -> {
                return new Operation(op.operator(), (Term_List) substitute(op.arguments(), x, s));
            }
            case Term_List list -> {
                return new Term_List(list.terms().stream().map(e -> substitute(e, x, s)).toList());
            }
            default -> {
                return t;
            }
        }
    }

    // --- side condition ----------------------------------------------------

    /**
     * @return whether {@code s} is free for {@code x} in {@code f}: no free
     *     occurrence of {@code x} lies within the scope of a {@code ∀} or
     *     {@code ∃} on a variable occurring in {@code s}.
     */
    private static boolean isFreeFor(Term s, Variable x, Formula f) {
        return isFreeFor(f, x, variablesOf(s), new HashSet<>());
    }

    /** @param scope the quantified variables whose scope we are currently within. */
    private static boolean isFreeFor(Formula f, Variable x, Set<Variable> sVariables,
                                     Set<Variable> scope) {
        switch (f) {
            case Comparative_Formula c -> {
                return !(occursIn(x, c.left()) || occursIn(x, c.right()))
                        || disjoint(scope, sVariables);
            }
            case Relation r -> {
                return !occursIn(x, r.arguments()) || disjoint(scope, sVariables);
            }
            case Logical_Formula l -> {
                return isFreeFor(l.left(), x, sVariables, scope)
                        && (l.right() == null || isFreeFor(l.right(), x, sVariables, scope));
            }
            case Existential_Formula q -> {
                if (q.variable().equals(x)) {
                    return true; // x is bound here; no free occurrence below
                }
                Set<Variable> inner = new HashSet<>(scope);
                inner.add(q.variable());
                return isFreeFor(q.formula(), x, sVariables, inner);
            }
            case Formula_List list -> {
                return list.formulas().stream().allMatch(g -> isFreeFor(g, x, sVariables, scope));
            }
            default -> {
                return true;
            }
        }
    }

    // --- helpers -----------------------------------------------------------

    private static boolean occursIn(Variable x, Term term) {
        switch (term) {
            case Variable v -> {
                return v.equals(x);
            }
            case Operation op -> {
                return occursIn(x, op.arguments());
            }
            case Term_List list -> {
                return list.terms().stream().anyMatch(t -> occursIn(x, t));
            }
            default -> {
                return false;
            }
        }
    }

    private static Set<Variable> variablesOf(Term term) {
        Set<Variable> variables = new HashSet<>();
        collectVariables(term, variables);
        return variables;
    }

    private static void collectVariables(Term term, Set<Variable> variables) {
        switch (term) {
            case Variable v -> variables.add(v);
            case Operation op -> collectVariables(op.arguments(), variables);
            case Term_List list -> list.terms().forEach(t -> collectVariables(t, variables));
            default -> { }
        }
    }

    private static boolean disjoint(Set<Variable> a, Set<Variable> b) {
        return a.stream().noneMatch(b::contains);
    }

    private static Set<Variable> scopeWith(Set<Variable> scope, Variable variable) {
        Set<Variable> inner = new HashSet<>(scope);
        inner.add(variable);
        return inner;
    }

    /**
     * Replaces every occurrence of the term {@code s} with {@code t}, failing if
     * an occurrence lies within the scope of a quantifier binding a variable of
     * {@code s} or {@code t}. Used to build the equality-substitution axiom.
     */
    private static final class Replacement {

        private final Term s;
        private final Term t;
        private final Set<Variable> sVariables;
        private final Set<Variable> tVariables;
        private int count;

        Replacement(Term s, Term t) {
            this.s = s;
            this.t = t;
            this.sVariables = variablesOf(s);
            this.tVariables = variablesOf(t);
        }

        Formula replace(Formula f, Set<Variable> scope) {
            return switch (f) {
                case Comparative_Formula c ->
                        new Comparative_Formula(replace(c.left(), scope), replace(c.right(), scope));
                case Relation r ->
                        new Relation(r.relation(), (Term_List) replace(r.arguments(), scope));
                case Logical_Formula l -> l.right() == null
                        ? new Logical_Formula(l.connective(), replace(l.left(), scope))
                        : new Logical_Formula(replace(l.left(), scope), l.connective(),
                                replace(l.right(), scope));
                case Existential_Formula q -> new Existential_Formula(q.variable(),
                        replace(q.formula(), scopeWith(scope, q.variable())), q.quantifier());
                case Formula_List list -> new Formula_List(
                        list.formulas().stream().map(g -> replace(g, scope)).toList());
                default -> f;
            };
        }

        private Term replace(Term term, Set<Variable> scope) {
            if (term.equals(s)) {
                if (!disjoint(scope, sVariables) || !disjoint(scope, tVariables)) {
                    throw new IllegalArgumentException(
                            "an occurrence of S is captured by a bound variable");
                }
                count++;
                return t;
            }
            return switch (term) {
                case Operation op ->
                        new Operation(op.operator(), (Term_List) replace(op.arguments(), scope));
                case Term_List list -> new Term_List(
                        list.terms().stream().map(e -> replace(e, scope)).toList());
                default -> term;
            };
        }
    }

    /**
     * Matches a formula {@code f2} against {@code f1} where a non-empty subset of
     * occurrences of {@code s} may have been replaced by {@code t}, checking that
     * each replaced occurrence is capture-free. Used to recognise the
     * equality-substitution axiom.
     */
    private static final class Substitution {

        private final Term s;
        private final Term t;
        private final Set<Variable> sVariables;
        private final Set<Variable> tVariables;
        private int count;

        Substitution(Term s, Term t) {
            this.s = s;
            this.t = t;
            this.sVariables = variablesOf(s);
            this.tVariables = variablesOf(t);
        }

        boolean matches(Formula f1, Formula f2, Set<Variable> scope) {
            switch (f1) {
                case Comparative_Formula a -> {
                    return f2 instanceof Comparative_Formula b
                            && matches(a.left(), b.left(), scope)
                            && matches(a.right(), b.right(), scope);
                }
                case Relation a -> {
                    return f2 instanceof Relation b && a.relation().equals(b.relation())
                            && matches(a.arguments(), b.arguments(), scope);
                }
                case Logical_Formula a -> {
                    if (!(f2 instanceof Logical_Formula b) || !a.connective().equals(b.connective())
                            || !matches(a.left(), b.left(), scope)) {
                        return false;
                    }
                    if (a.right() == null || b.right() == null) {
                        return a.right() == null && b.right() == null;
                    }
                    return matches(a.right(), b.right(), scope);
                }
                case Existential_Formula a -> {
                    return f2 instanceof Existential_Formula b
                            && a.quantifier().equals(b.quantifier())
                            && a.variable().equals(b.variable())
                            && matches(a.formula(), b.formula(), scopeWith(scope, a.variable()));
                }
                case Formula_List a -> {
                    if (!(f2 instanceof Formula_List b)
                            || a.formulas().size() != b.formulas().size()) {
                        return false;
                    }
                    for (int i = 0; i < a.formulas().size(); i++) {
                        if (!matches(a.formulas().get(i), b.formulas().get(i), scope)) {
                            return false;
                        }
                    }
                    return true;
                }
                default -> {
                    return f1.equals(f2);
                }
            }
        }

        private boolean matches(Term t1, Term t2, Set<Variable> scope) {
            if (t1.equals(s)) {
                if (t2.equals(t)) {
                    // a replaced occurrence: it must be capture-free
                    if (disjoint(scope, sVariables) && disjoint(scope, tVariables)) {
                        count++;
                        return true;
                    }
                    return false;
                }
                return t1.equals(t2); // an unreplaced occurrence of S
            }
            return switch (t1) {
                case Operation a -> t2 instanceof Operation b && a.operator().equals(b.operator())
                        && matches(a.arguments(), b.arguments(), scope);
                case Term_List a -> matchesList(a, t2, scope);
                default -> t1.equals(t2);
            };
        }

        private boolean matchesList(Term_List a, Term t2, Set<Variable> scope) {
            if (!(t2 instanceof Term_List b) || a.terms().size() != b.terms().size()) {
                return false;
            }
            for (int i = 0; i < a.terms().size(); i++) {
                if (!matches(a.terms().get(i), b.terms().get(i), scope)) {
                    return false;
                }
            }
            return true;
        }
    }

    /** @return whether {@code f} is a tautology, treating unevaluable formulas as not. */
    private static boolean isTautology(Formula f) {
        try {
            return Validator.isTautology(f);
        } catch (IllegalArgumentException e) {
            // a construct with no truth rule (e.g. a quantifier) is not a tautology here
            return false;
        }
    }
}
