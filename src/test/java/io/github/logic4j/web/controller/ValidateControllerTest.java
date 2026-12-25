package io.github.logic4j.web.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.logic4j.web.controller.admin.ValidateController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(ValidateController.class)
class ValidateControllerTest {

    @Autowired
    private MockMvc mvc;

    private void send(String json, ResultAssertions assertions) throws Exception {
        send("/api/validate", json, assertions);
    }

    private void send(String path, String json, ResultAssertions assertions) throws Exception {
        assertions.apply(mvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)));
    }

    @FunctionalInterface
    private interface ResultAssertions {
        void apply(ResultActions actions) throws Exception;
    }

    @Test
    void reportsATautology() throws Exception {
        send("{\"input\":\"(P = Q) → (P = Q)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.tautology").value(true))
                .andExpect(jsonPath("$.symbol").value("((P = Q) → (P = Q))")));
    }

    @Test
    void reportsANonTautology() throws Exception {
        send("{\"input\":\"(P = Q) ∨ (X = Z)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.tautology").value(false)));
    }

    @Test
    void relationOrItsNegationIsATautology() throws Exception {
        send("{\"input\":\"R(x) ∨ ~R(x)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.tautology").value(true)));
    }

    @Test
    void returnsATruthTable() throws Exception {
        // two atoms -> 4 rows; columns are the two atoms plus the formula
        send("/api/truth-table", "{\"input\":\"(P = Q) ∨ (X = Z)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.atoms.length()").value(2))
                .andExpect(jsonPath("$.atoms[0]").value("(P = Q)"))
                .andExpect(jsonPath("$.rows.length()").value(4))
                .andExpect(jsonPath("$.rows[0].values").value(org.hamcrest.Matchers.contains("T", "T")))
                .andExpect(jsonPath("$.rows[0].result").value("T"))
                .andExpect(jsonPath("$.rows[3].values").value(org.hamcrest.Matchers.contains("F", "F")))
                .andExpect(jsonPath("$.rows[3].result").value("F")));
    }

    @Test
    void rejectsATerm() throws Exception {
        send("{\"input\":\"P\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").value(containsString("not a formula"))));
    }

    @Test
    void reportsParseError() throws Exception {
        send("{\"input\":\"(P = Q\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").isNotEmpty()));
    }
}
