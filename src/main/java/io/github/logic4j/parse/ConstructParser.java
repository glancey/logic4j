package io.github.logic4j.parse;

import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Term;
import java.util.function.Predicate;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

/**
 * Reads the textual rendering produced by the {@code symbol()} methods of the
 * {@link Term} and {@link Formula} constructs back into those constructs.
 *
 * <p>The accepted grammar is defined by the ANTLR {@code LogicLexer}/
 * {@code LogicParser} grammars (see {@code src/main/antlr4} and
 * {@code docs/grammar.ebnf}); this class drives the generated parser and hands
 * the tree to {@link ConstructBuilder}, which builds the constructs and applies
 * the semantic rules (operation vs relation, term vs formula).</p>
 *
 * <p>A name beginning with a lower-case letter is treated as a relation (and so
 * a formula) and one beginning with an upper-case letter as an operation (a
 * term); callers with a known signature can override this with
 * {@link #parse(String, Predicate)}. The outermost parentheses of a top-level
 * comparative, logical or quantified formula may be omitted.</p>
 */
public final class ConstructParser {

    /**
     * The default rule for telling a relation from an operation: a name that
     * begins with a lower-case letter is a relation.
     */
    private static final Predicate<String> LOWER_CASE_IS_RELATION =
            name -> !name.isEmpty() && name.charAt(0) >= 'a' && name.charAt(0) <= 'z';

    private ConstructParser() {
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
        LogicLexer lexer = new LogicLexer(CharStreams.fromString(text));
        lexer.removeErrorListeners();
        lexer.addErrorListener(ThrowingErrorListener.INSTANCE);
        LogicParser parser = new LogicParser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        parser.addErrorListener(ThrowingErrorListener.INSTANCE);
        LogicParser.StartContext tree = parser.start();
        return new ConstructBuilder(isRelation).visit(tree);
    }

    /** Turns a lexer or parser syntax error into a {@link ParseException}. */
    private static final class ThrowingErrorListener extends BaseErrorListener {

        static final ThrowingErrorListener INSTANCE = new ThrowingErrorListener();

        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line,
                                int charPositionInLine, String message, RecognitionException e) {
            int position = offendingSymbol instanceof Token token
                    ? token.getStartIndex() : charPositionInLine;
            throw new ParseException(message, Math.max(position, 0));
        }
    }
}
