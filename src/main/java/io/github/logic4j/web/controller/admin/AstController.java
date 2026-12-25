package io.github.logic4j.web.controller.admin;

import io.github.logic4j.constructs.Ast;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.parse.Parse;
import io.github.logic4j.parse.ParseException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoint that renders the abstract-syntax tree of a submitted term or
 * formula, delegating to {@link Ast}.
 */
@RestController
public class AstController {

    /** The submitted text. */
    public record AstRequest(String input) {
    }

    /**
     * The outcome of rendering an AST.
     *
     * @param valid  whether the input was a well-formed term or formula
     * @param symbol the normalised rendering of the construct when valid
     * @param tree   the indented abstract-syntax tree when valid
     * @param error  the error message when invalid, otherwise {@code null}
     */
    public record AstResponse(boolean valid, String symbol, String tree, String error) {
    }

    @PostMapping(value = "/api/admin/ast",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public AstResponse ast(@RequestBody AstRequest request) {
        try {
            Object node = Parse.parseConstruct(request.input());
            String symbol = node instanceof Formula formula
                    ? formula.symbol() : ((Term) node).symbol();
            return new AstResponse(true, symbol, Ast.render(node), null);
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return new AstResponse(false, null, null, e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return new AstResponse(false, null, null, e.getMessage());
        }
    }
}
