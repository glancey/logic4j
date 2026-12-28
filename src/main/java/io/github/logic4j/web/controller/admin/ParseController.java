package io.github.logic4j.web.controller.admin;

import io.github.logic4j.parse.Parse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoint that checks a term or formula for structural well-formedness,
 * delegating to {@link Parse}. There is no signature: relations are told from
 * operations by first letter, so arbitrary (and any number of) predicate and
 * constant names are accepted. Backs the Parse tab's independent cross-check of
 * LLM output.
 */
@RestController
public class ParseController {

    /** The submitted text. */
    public record ParseRequest(String input) {
    }

    @PostMapping(value = "/api/parse/wellformed",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Parse.Result wellFormed(@RequestBody ParseRequest request) {
        return Parse.wellFormed(request.input());
    }
}
