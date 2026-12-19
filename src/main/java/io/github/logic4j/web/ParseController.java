package io.github.logic4j.web;

import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.parse.ConstructParser;
import io.github.logic4j.parse.ParseException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint that parses a submitted term or formula and reports its type.
 */
@RestController
public class ParseController {

    /** The submitted text. */
    public record ParseRequest(String input) {
    }

    /**
     * The outcome of a parse.
     *
     * @param valid  whether the input was a well-formed term or formula
     * @param kind   {@code "term"} or {@code "formula"} when valid, otherwise {@code null}
     * @param type   the specific construct type (e.g. {@code Comparative_Formula}) when valid
     * @param symbol the normalised rendering of the construct when valid
     * @param error  the error message when invalid, otherwise {@code null}
     */
    public record ParseResponse(boolean valid, String kind, String type, String symbol,
                                String error) {

        static ParseResponse ok(String kind, Object node, String symbol) {
            return new ParseResponse(true, kind, node.getClass().getSimpleName(), symbol, null);
        }

        static ParseResponse error(String message) {
            return new ParseResponse(false, null, null, null, message);
        }
    }

    @PostMapping(value = "/api/parse",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ParseResponse parse(@RequestBody ParseRequest request) {
        try {
            Object node = ConstructParser.parse(request.input());
            if (node instanceof Formula formula) {
                return ParseResponse.ok("formula", node, formula.symbol());
            }
            Term term = (Term) node;
            return ParseResponse.ok("term", node, term.symbol());
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return ParseResponse.error(e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return ParseResponse.error(e.getMessage());
        }
    }
}
