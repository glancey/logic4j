package io.github.logic4j.web;

import io.github.logic4j.constructs.Constant;
import io.github.logic4j.constructs.Formula;
import io.github.logic4j.constructs.Operation;
import io.github.logic4j.constructs.Relation;
import io.github.logic4j.constructs.Term;
import io.github.logic4j.constructs.Term_List;
import io.github.logic4j.parse.ConstructParser;
import io.github.logic4j.parse.ParseException;
import io.github.logic4j.primitives.Operation_Symbol;
import io.github.logic4j.primitives.Relation_Symbol;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints that check and build terms and formulas over the fixed
 * {@link Signature} the app recognises.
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

    /** The symbols the app recognises, for the client to build its menus. */
    public record SignatureResponse(List<Signature.SymbolDef> operations, List<String> constants,
                                    List<String> relations, int relationMinArity) {
    }

    @GetMapping(value = "/api/signature", produces = MediaType.APPLICATION_JSON_VALUE)
    public SignatureResponse signature() {
        return new SignatureResponse(Signature.OPERATIONS, Signature.CONSTANTS,
                Signature.RELATIONS, Signature.RELATION_MIN_ARITY);
    }

    @PostMapping(value = "/api/parse",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ParseResponse parse(@RequestBody ParseRequest request) {
        try {
            Object node = ConstructParser.parse(request.input(), Signature::isRelationName);
            Signature.validate(node);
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

    /**
     * A request to build a constant, operation or relation from the signature.
     *
     * @param kind   {@code "constant"}, {@code "operation"} or {@code "relation"}
     * @param symbol the operation/relation/constant symbol
     * @param args   the argument terms, each a term string parsed on the server
     */
    public record BuildRequest(String kind, String symbol, List<String> args) {
    }

    @PostMapping(value = "/api/build",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ParseResponse build(@RequestBody BuildRequest request) {
        try {
            String kind = request.kind() == null ? "" : request.kind().trim().toLowerCase();
            return switch (kind) {
                case "constant" -> validated("term", new Constant(request.symbol()));
                case "operation" -> {
                    Term_List args = arguments(request.args());
                    yield validated("term", new Operation(
                            new Operation_Symbol(request.symbol(), args.terms().size()), args));
                }
                case "relation" -> {
                    Term_List args = arguments(request.args());
                    yield validated("formula", new Relation(
                            new Relation_Symbol(request.symbol(), args.terms().size()), args));
                }
                default -> ParseResponse.error("unknown kind: " + request.kind());
            };
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return ParseResponse.error("argument: " + e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return ParseResponse.error(e.getMessage());
        }
    }

    /** Checks the construct against the signature, then reports it. */
    private static ParseResponse validated(String kind, Object node) {
        Signature.validate(node);
        String symbol = node instanceof Formula formula ? formula.symbol() : ((Term) node).symbol();
        return ParseResponse.ok(kind, node, symbol);
    }

    /** Parses each argument string into a signature-valid {@link Term}, in order. */
    private static Term_List arguments(List<String> args) {
        List<Term> terms = new ArrayList<>();
        if (args != null) {
            for (String arg : args) {
                Object node = ConstructParser.parse(arg, Signature::isRelationName);
                if (!(node instanceof Term term)) {
                    throw new IllegalArgumentException("argument must be a term, not a formula: " + arg);
                }
                Signature.validate(term);
                terms.add(term);
            }
        }
        return new Term_List(terms);
    }
}
