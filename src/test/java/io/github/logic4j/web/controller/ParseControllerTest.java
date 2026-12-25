package io.github.logic4j.web.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.logic4j.web.controller.admin.ParseController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ParseController.class)
class ParseControllerTest {

    @Autowired
    private MockMvc mvc;

    private void send(String path, String json, ResultAssertions assertions) throws Exception {
        assertions.apply(mvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)));
    }

    @FunctionalInterface
    private interface ResultAssertions {
        void apply(ResultActions actions) throws Exception;
    }

    // --- /api/admin/signature ----------------------------------------------------

    @Test
    void reportsSignature() throws Exception {
        mvc.perform(get("/api/admin/signature"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.constants").value(org.hamcrest.Matchers.contains("P", "Q", "X", "Z")))
                .andExpect(jsonPath("$.operations.length()").value(6))
                .andExpect(jsonPath("$.operations[0].symbol").value("+"))
                .andExpect(jsonPath("$.operations[0].arity").value(2))
                .andExpect(jsonPath("$.operations[3].symbol").value("%"))
                .andExpect(jsonPath("$.operations[3].arity").value(1))
                .andExpect(jsonPath("$.operations[4].symbol").value("<"))
                .andExpect(jsonPath("$.operations[4].arity").value(2))
                .andExpect(jsonPath("$.operations[5].symbol").value(">"))
                .andExpect(jsonPath("$.operations[5].arity").value(2))
                .andExpect(jsonPath("$.relations").value(org.hamcrest.Matchers.contains("R", "S", "T")))
                .andExpect(jsonPath("$.relationMinArity").value(1));
    }

    // --- /api/admin/parse --------------------------------------------------------

    @Test
    void parsesValidFormula() throws Exception {
        send("/api/admin/parse", "{\"input\":\"(P = Q)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.kind").value("formula"))
                .andExpect(jsonPath("$.type").value("Comparative_Formula"))
                .andExpect(jsonPath("$.symbol").value("(P = Q)")));
    }

    @Test
    void parsesUpperCaseRelationBySignature() throws Exception {
        // R is upper-case, which the default parser would read as an operation;
        // signature awareness classifies R(...) as a relation
        send("/api/admin/parse", "{\"input\":\"R(P, Q)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.kind").value("formula"))
                .andExpect(jsonPath("$.type").value("Relation"))
                .andExpect(jsonPath("$.symbol").value("R(P, Q)")));
    }

    @Test
    void parsesRelationWithMoreThanTwoArguments() throws Exception {
        send("/api/admin/parse", "{\"input\":\"R(P, Q, X)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Relation"))
                .andExpect(jsonPath("$.symbol").value("R(P, Q, X)")));
    }

    @Test
    void parsesUnaryRelation() throws Exception {
        send("/api/admin/parse", "{\"input\":\"R(P)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Relation"))
                .andExpect(jsonPath("$.symbol").value("R(P)")));
    }

    @Test
    void parsesWithoutOutermostParentheses() throws Exception {
        send("/api/admin/parse", "{\"input\":\"R(P, Q) ∧ S(X, Z)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Logical_Formula"))
                .andExpect(jsonPath("$.symbol").value("(R(P, Q) ∧ S(X, Z))")));
    }

    @Test
    void reportsParseError() throws Exception {
        send("/api/admin/parse", "{\"input\":\"(P = Q\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").isNotEmpty()));
    }

    @Test
    void rejectsSymbolOutsideSignatureWhenParsing() throws Exception {
        // C is not a defined constant
        send("/api/admin/parse", "{\"input\":\"(C = P)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("not a defined constant"))));
    }

    // --- /api/admin/build success ------------------------------------------------

    @Test
    void buildsConstant() throws Exception {
        send("/api/admin/build", "{\"kind\":\"constant\",\"symbol\":\"P\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Constant"))
                .andExpect(jsonPath("$.symbol").value("P")));
    }

    @Test
    void buildsOperation() throws Exception {
        send("/api/admin/build", "{\"kind\":\"operation\",\"symbol\":\"+\",\"args\":[\"P\",\"Q\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Operation"))
                .andExpect(jsonPath("$.symbol").value("+(P, Q)")));
    }

    @Test
    void buildsRelation() throws Exception {
        send("/api/admin/build", "{\"kind\":\"relation\",\"symbol\":\"R\",\"args\":[\"P\",\"Q\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Relation"))
                .andExpect(jsonPath("$.symbol").value("R(P, Q)")));
    }

    @Test
    void buildsVariadicRelation() throws Exception {
        send("/api/admin/build", "{\"kind\":\"relation\",\"symbol\":\"S\",\"args\":[\"P\",\"Q\",\"X\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Relation"))
                .andExpect(jsonPath("$.symbol").value("S(P, Q, X)")));
    }

    @Test
    void buildsUnaryRelation() throws Exception {
        send("/api/admin/build", "{\"kind\":\"relation\",\"symbol\":\"R\",\"args\":[\"P\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Relation"))
                .andExpect(jsonPath("$.symbol").value("R(P)")));
    }

    @Test
    void rejectsRelationWithNoArgumentsWhenBuilding() throws Exception {
        send("/api/admin/build", "{\"kind\":\"relation\",\"symbol\":\"R\",\"args\":[]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("positive integer"))));
    }

    // --- /api/admin/build errors -------------------------------------------------

    @Test
    void rejectsWrongArity() throws Exception {
        // + is defined as arity 2
        send("/api/admin/build", "{\"kind\":\"operation\",\"symbol\":\"+\",\"args\":[\"P\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("arity"))));
    }

    @Test
    void rejectsUndefinedOperation() throws Exception {
        send("/api/admin/build", "{\"kind\":\"operation\",\"symbol\":\"F\",\"args\":[\"P\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("not a defined operation"))));
    }

    @Test
    void rejectsUndefinedConstant() throws Exception {
        send("/api/admin/build", "{\"kind\":\"constant\",\"symbol\":\"C\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("not a defined constant"))));
    }

    @Test
    void rejectsArgumentOutsideSignature() throws Exception {
        // the argument C is not a defined constant
        send("/api/admin/build", "{\"kind\":\"operation\",\"symbol\":\"%\",\"args\":[\"C\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("not a defined constant"))));
    }

    @Test
    void rejectsFormulaArgument() throws Exception {
        send("/api/admin/build", "{\"kind\":\"operation\",\"symbol\":\"%\",\"args\":[\"(P = Q)\"]}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error")
                        .value("argument must be a term, not a formula: (P = Q)")));
    }

    @Test
    void rejectsUnknownKind() throws Exception {
        send("/api/admin/build", "{\"kind\":\"widget\",\"symbol\":\"P\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value("unknown kind: widget")));
    }
}
