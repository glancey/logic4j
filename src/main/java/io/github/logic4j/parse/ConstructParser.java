package io.github.logic4j.parse;

import io.github.logic4j.constructs.Comparative_Formula;
import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Existential_Formula;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Logical_Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.constructs.Variable;
import io.github.logic4j.primitives.Logical_Symbol;
import io.github.logic4j.primitives.Operation_Symbol;
import io.github.logic4j.primitives.Relation_Symbol;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * A recursive-descent parser that reads the textual rendering produced by the
 * {@code symbol()} methods of the {@link Term} and {@link Formula} constructs
 * back into those constructs.
 *
 * <p>The accepted grammar mirrors the output of {@code symbol()}:</p>
 * <ul>
 *   <li>a <em>variable</em> is a single lower-case letter optionally followed
 *       by primes, e.g. {@code x}, {@code x'};</li>
 *   <li>a <em>constant</em> is any other operation/constant symbol, e.g. {@code C};</li>
 *   <li>an <em>operation</em> is {@code name(t1, t2, ...)} where {@code name}
 *       begins with an upper-case letter;</li>
 *   <li>a <em>relation</em> is {@code name(t1, t2, ...)} where {@code name}
 *       begins with a lower-case letter (a formula);</li>
 *   <li>a <em>comparative</em> is {@code (term = term)};</li>
 *   <li>a <em>logical</em> formula is {@code (formula ∧ formula)} (or
 *       {@code ∨ → ↔}) or the unary {@code ~formula};</li>
 *   <li>an <em>existential</em> formula is {@code (∀variable formula)} or
 *       {@code (∃variable formula)}.</li>
 * </ul>
 *
 * <p>Whitespace between tokens is tolerated. A name beginning with a lower-case
 * letter is always treated as a relation (formula) and one beginning with an
 * upper-case letter as an operation (term). The outermost parentheses of a
 * top-level comparative, logical or quantified formula may be omitted, so
 * {@code P = Q} parses the same as {@code (P = Q)}; inner formulas still require
 * their parentheses.</p>
 *
 * <p>The structural list wrappers {@link Term_List} and
 * {@link io.github.logic4j.constructs.Formula_List} are intentionally out of
 * scope: {@link #parse(String)} reads a single top-level {@link Term} or
 * {@link Formula}. {@code Term_List} appears only internally as an operation's
 * or relation's comma-separated argument list, and a bare, space-separated list
 * of terms or formulas is not an accepted top-level input.</p>
 */
public final class ConstructParser {

    private static final char PRIME = io.github.logic4j.primitives.Individual_Variable.PRIME;

    private static final Pattern VARIABLE = Pattern.compile("[a-z]" + PRIME + "*");

    /**
     * The default rule for telling a relation from an operation: a name that
     * begins with a lower-case letter is a relation.
     */
    private static final Predicate<String> LOWER_CASE_IS_RELATION =
            name -> !name.isEmpty() && name.charAt(0) >= 'a' && name.charAt(0) <= 'z';

    private final String input;
    private final Predicate<String> isRelation;
    private int pos;

    private ConstructParser(String input, Predicate<String> isRelation) {
        this.input = input;
        this.isRelation = isRelation;
    }

    /**
     * Parses a single term or formula from the given text, telling relations
     * from operations by their first letter (lower-case names are relations).
     *
     * @param text the text to parse
     * @return the parsed construct, which is either a {@link Term} or a {@link Formula}
     * @throws ParseException if the text is not a well-formed term or formula
     */
    public static Object parse(String text) {
        return parse(text, LOWER_CASE_IS_RELATION);
    }

    /**
     * Parses a single term or formula, using the given predicate to decide
     * whether a {@code name(...)} application is a relation (formula) rather than
     * an operation (term). This lets a caller with a known signature classify
     * symbols that the default first-letter rule would misread.
     *
     * @param text       the text to parse
     * @param isRelation returns {@code true} if the given name denotes a relation
     * @return the parsed construct, which is either a {@link Term} or a {@link Formula}
     * @throws ParseException if the text is not a well-formed term or formula
     */
    public static Object parse(String text, Predicate<String> isRelation) {
        if (text == null) {
            throw new ParseException("input must not be null", 0);
        }
        ConstructParser parser = new ConstructParser(text, isRelation);
        parser.skipWhitespace();
        if (!parser.hasNext()) {
            throw new ParseException("input is empty", 0);
        }
        Object node = parser.parseTopLevel();
        parser.skipWhitespace();
        if (parser.hasNext()) {
            throw new ParseException("unexpected trailing input", parser.pos);
        }
        return node;
    }

    /**
     * Parses the whole input, permitting the outermost parentheses of a
     * comparative, logical or quantified formula to be omitted — so
     * {@code P = Q} and {@code R(P, Q) ∧ S(X, Z)} parse the same as their fully
     * parenthesised forms. Inner formulas still require their parentheses.
     */
    private Object parseTopLevel() {
        skipWhitespace();
        if (!hasNext()) {
            throw new ParseException("unexpected end of input", pos);
        }
        char c = peek();
        if (c == Logical_Symbol.FOR_EACH || c == Logical_Symbol.EXISTS) {
            pos++;
            Variable variable = parseBoundVariable();
            Formula formula = asFormula(parseElement(), "body of a quantifier");
            return guard(() -> new Existential_Formula(variable, formula, new Logical_Symbol(c)));
        }
        Object left = parseElement();
        skipWhitespace();
        if (!hasNext()) {
            return left;
        }
        char op = peek();
        if (op == Logical_Symbol.EQUALS) {
            pos++;
            Term right = asTerm(parseElement(), "right side of '='");
            Term leftTerm = asTerm(left, "left side of '='");
            return guard(() -> new Comparative_Formula(leftTerm, right));
        }
        if (isConnective(op)) {
            pos++;
            Formula right = asFormula(parseElement(), "right side of a connective");
            Formula leftFormula = asFormula(left, "left side of a connective");
            return guard(() -> new Logical_Formula(leftFormula, new Logical_Symbol(op), right));
        }
        return left;
    }

    /** Parses one element, which may be a {@link Term} or a {@link Formula}. */
    private Object parseElement() {
        skipWhitespace();
        if (!hasNext()) {
            throw new ParseException("unexpected end of input", pos);
        }
        char c = peek();
        if (c == Logical_Symbol.NOT) {
            return parseNegation();
        }
        if (c == Logical_Symbol.LEFT) {
            return parseParenthesised();
        }
        String name = readName();
        if (hasNext() && peek() == Logical_Symbol.LEFT) {
            return isRelation.test(name)
                    ? parseRelation(name)
                    : parseOperation(name);
        }
        return parseAtom(name);
    }

    private Formula parseNegation() {
        expect(Logical_Symbol.NOT);
        Object inner = parseElement();
        return new Logical_Formula(Logical_Symbol.not(), asFormula(inner, "operand of '~'"));
    }

    /** Parses a comparative, logical or existential formula enclosed in parentheses. */
    private Formula parseParenthesised() {
        expect(Logical_Symbol.LEFT);
        skipWhitespace();
        if (!hasNext()) {
            throw new ParseException("unexpected end of input after '('", pos);
        }
        char c = peek();
        if (c == Logical_Symbol.FOR_EACH || c == Logical_Symbol.EXISTS) {
            pos++;
            Variable variable = parseBoundVariable();
            Formula formula = asFormula(parseElement(), "body of a quantifier");
            expect(Logical_Symbol.RIGHT);
            return guard(() -> new Existential_Formula(variable, formula, new Logical_Symbol(c)));
        }

        Object left = parseElement();
        skipWhitespace();
        if (!hasNext()) {
            throw new ParseException("expected '=' or a connective", pos);
        }
        char op = peek();
        if (op == Logical_Symbol.EQUALS) {
            pos++;
            Term right = asTerm(parseElement(), "right side of '='");
            expect(Logical_Symbol.RIGHT);
            Term leftTerm = asTerm(left, "left side of '='");
            return guard(() -> new Comparative_Formula(leftTerm, right));
        }
        if (isConnective(op)) {
            pos++;
            Formula right = asFormula(parseElement(), "right side of a connective");
            expect(Logical_Symbol.RIGHT);
            Formula leftFormula = asFormula(left, "left side of a connective");
            return guard(() -> new Logical_Formula(leftFormula, new Logical_Symbol(op), right));
        }
        throw new ParseException("expected '=' or a connective but found '" + op + "'", pos);
    }

    private Term parseOperation(String name) {
        Term_List arguments = parseArguments();
        return guard(() -> new Operation(new Operation_Symbol(name, arguments.terms().size()),
                arguments));
    }

    private Formula parseRelation(String name) {
        Term_List arguments = parseArguments();
        return guard(() -> new Relation(new Relation_Symbol(name, arguments.terms().size()),
                arguments));
    }

    /** Parses a parenthesised, comma-separated list of term arguments. */
    private Term_List parseArguments() {
        expect(Logical_Symbol.LEFT);
        List<Term> terms = new ArrayList<>();
        skipWhitespace();
        if (hasNext() && peek() == Logical_Symbol.RIGHT) {
            pos++;
            return new Term_List(terms);
        }
        terms.add(asTerm(parseElement(), "argument"));
        skipWhitespace();
        while (hasNext() && peek() == ',') {
            pos++;
            terms.add(asTerm(parseElement(), "argument"));
            skipWhitespace();
        }
        expect(Logical_Symbol.RIGHT);
        return new Term_List(terms);
    }

    /** Parses a bare symbol into a {@link Variable} or a {@link Constant}. */
    private Term parseAtom(String name) {
        if (VARIABLE.matcher(name).matches()) {
            return guard(() -> new Variable(name));
        }
        return guard(() -> new Constant(name));
    }

    // --- token helpers -----------------------------------------------------

    private String readName() {
        int start = pos;
        while (hasNext()) {
            char c = peek();
            if (Character.isWhitespace(c) || c == ',' || Logical_Symbol.isSymbol(c)) {
                break;
            }
            pos++;
        }
        if (pos == start) {
            throw new ParseException("expected a symbol", pos);
        }
        return input.substring(start, pos);
    }

    private boolean isConnective(char c) {
        return c == Logical_Symbol.AND || c == Logical_Symbol.OR
                || c == Logical_Symbol.IF || c == Logical_Symbol.IFF;
    }

    private void expect(char expected) {
        skipWhitespace();
        if (!hasNext() || input.charAt(pos) != expected) {
            throw new ParseException("expected '" + expected + "'", pos);
        }
        pos++;
    }

    private boolean hasNext() {
        return pos < input.length();
    }

    private char peek() {
        return input.charAt(pos);
    }

    private void skipWhitespace() {
        while (hasNext() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
    }

    // --- kind checks -------------------------------------------------------

    private Term asTerm(Object node, String role) {
        if (node instanceof Term term) {
            return term;
        }
        throw new ParseException("the " + role + " must be a term, not a formula", pos);
    }

    private Formula asFormula(Object node, String role) {
        if (node instanceof Formula formula) {
            return formula;
        }
        throw new ParseException("the " + role + " must be a formula, not a term", pos);
    }

    /**
     * Reads the variable bound by a quantifier: a single lower-case letter
     * followed by zero or more primes. Unlike {@link #readName()} this stops as
     * soon as the variable ends, so the variable may be followed immediately by
     * its body (e.g. {@code ∀xp(x)}) without a separator.
     */
    private Variable parseBoundVariable() {
        skipWhitespace();
        int start = pos;
        if (hasNext() && peek() >= 'a' && peek() <= 'z') {
            pos++;
            while (hasNext() && peek() == PRIME) {
                pos++;
            }
        }
        if (pos == start) {
            throw new ParseException("a quantifier must bind a variable", pos);
        }
        String name = input.substring(start, pos);
        return guard(() -> new Variable(name));
    }

    /** Runs a construct factory, translating the library's validation errors. */
    private <T> T guard(java.util.function.Supplier<T> factory) {
        try {
            return factory.get();
        } catch (IllegalArgumentException e) {
            throw new ParseException(e.getMessage(), pos);
        }
    }
}
