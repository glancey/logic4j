package io.github.logic4j.web.controller.admin;

import io.github.logic4j.constructs.Formula;
import io.github.logic4j.parse.Parse;
import io.github.logic4j.parse.ParseException;
import io.github.logic4j.validate.Validator;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP endpoint that reports whether a submitted formula is a tautology,
 * delegating to {@link Validator}.
 */
@RestController
public class ValidateController {

    /** The submitted text. */
    public record ValidateRequest(String input) {
    }

    /**
     * The outcome of a validation.
     *
     * @param valid     whether the input was a well-formed, evaluable formula
     * @param tautology whether the formula is true under every assignment, or
     *                  {@code null} when invalid
     * @param symbol    the normalised rendering of the formula when valid
     * @param error     the error message when invalid, otherwise {@code null}
     */
    public record ValidateResponse(boolean valid, Boolean tautology, String symbol, String error) {
    }

    @PostMapping(value = "/api/validate",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ValidateResponse validate(@RequestBody ValidateRequest request) {
        try {
            Formula formula = Parse.parseFormula(request.input());
            return new ValidateResponse(true, Validator.isTautology(formula), formula.symbol(), null);
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return new ValidateResponse(false, null, null, e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return new ValidateResponse(false, null, null, e.getMessage());
        }
    }

    /**
     * The truth table of a formula.
     *
     * @param valid  whether the input was a well-formed, evaluable formula
     * @param symbol the normalised rendering of the formula when valid
     * @param atoms  the atomic sub-formula symbols (table columns) when valid
     * @param rows   one row per assignment when valid
     * @param error  the error message when invalid, otherwise {@code null}
     */
    public record TruthTableResponse(boolean valid, String symbol, List<String> atoms,
                                     List<Validator.TruthTable.Row> rows, String error) {
    }

    @PostMapping(value = "/api/truth-table",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public TruthTableResponse truthTable(@RequestBody ValidateRequest request) {
        try {
            Formula formula = Parse.parseFormula(request.input());
            Validator.TruthTable table = Validator.truthTable(formula);
            return new TruthTableResponse(true, formula.symbol(), table.atoms(), table.rows(), null);
        } catch (ParseException e) {
            String where = e.position() > 0 ? " (position " + e.position() + ")" : "";
            return new TruthTableResponse(false, null, null, null, e.getMessage() + where);
        } catch (IllegalArgumentException e) {
            return new TruthTableResponse(false, null, null, null, e.getMessage());
        }
    }
}
