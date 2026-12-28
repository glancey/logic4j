package io.github.logic4j.web.controller;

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

    private void send(String json, ResultAssertions assertions) throws Exception {
        assertions.apply(mvc.perform(post("/api/parse/wellformed")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)));
    }

    @FunctionalInterface
    private interface ResultAssertions {
        void apply(ResultActions actions) throws Exception;
    }

    @Test
    void parsesAFormula() throws Exception {
        send("{\"input\":\"(P = Q)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.kind").value("formula"))
                .andExpect(jsonPath("$.type").value("Comparative_Formula")));
    }

    @Test
    void acceptsAnyRelationName_noSignature() throws Exception {
        // "dog" is in no signature; the signature-free parse accepts it by the
        // first-letter rule (lower-case name is a relation).
        send("{\"input\":\"dog(P)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.type").value("Relation")));
    }

    @Test
    void parsesATerm() throws Exception {
        send("{\"input\":\"P\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.kind").value("term"))
                .andExpect(jsonPath("$.type").value("Constant")));
    }

    @Test
    void reportsParseError() throws Exception {
        send("{\"input\":\"(P = Q\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").isNotEmpty()));
    }
}
