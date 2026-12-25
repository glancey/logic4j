package io.github.logic4j.web.controller.admin;

import io.github.logic4j.parse.Parse;
import io.github.logic4j.parse.Signature;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoints that check and build terms and formulas, delegating the logic
 * to {@link Parse} over the fixed {@link Signature}.
 */
@RestController
public class ParseController {

    /** The submitted text. */
    public record ParseRequest(String input) {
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

    /** The symbols the app recognises, for the client to build its menus. */
    public record SignatureResponse(List<Signature.SymbolDef> operations, List<String> constants,
                                    List<String> relations, int relationMinArity) {
    }

    @GetMapping(value = "/api/admin/signature", produces = MediaType.APPLICATION_JSON_VALUE)
    public SignatureResponse signature() {
        return new SignatureResponse(Signature.OPERATIONS, Signature.CONSTANTS,
                Signature.RELATIONS, Signature.RELATION_MIN_ARITY);
    }

    @PostMapping(value = "/api/admin/parse",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Parse.Result parse(@RequestBody ParseRequest request) {
        return Parse.parse(request.input());
    }

    @PostMapping(value = "/api/admin/build",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Parse.Result build(@RequestBody BuildRequest request) {
        return Parse.build(request.kind(), request.symbol(), request.args());
    }
}
