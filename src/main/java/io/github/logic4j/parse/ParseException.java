package io.github.logic4j.parse;

/**
 * Thrown by {@link ConstructParser} when the input text cannot be parsed into a
 * {@link io.github.logic4j.constructs.Term} or
 * {@link io.github.logic4j.constructs.Formula}.
 */
public class ParseException extends RuntimeException {

    private final int position;

    /**
     * @param message  a human-readable description of the problem
     * @param position the character offset in the input where the problem was detected
     */
    public ParseException(String message, int position) {
        super(message);
        this.position = position;
    }

    /**
     * @return the character offset in the input where the problem was detected
     */
    public int position() {
        return position;
    }
}
