package io.github.logic4j.parse;

import io.github.logic4j.constructs.Ast;

/**
 * Command-line tool that parses a term or formula and prints its abstract-syntax
 * tree. Reads the input from the command-line arguments:
 *
 * <pre>
 * java -cp target/classes io.github.logic4j.parse.AstTool "(p(C) ∧ q(D))"
 * </pre>
 */
public final class AstTool {

    private AstTool() {
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("usage: AstTool <term-or-formula>");
            return;
        }
        String input = String.join(" ", args);
        try {
            System.out.println(Ast.render(ConstructParser.parse(input)));
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            System.err.println("parse error: " + e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
        }
    }
}
