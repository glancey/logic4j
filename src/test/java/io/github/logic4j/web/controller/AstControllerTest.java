package io.github.logic4j.web.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.logic4j.web.controller.admin.AstController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(AstController.class)
class AstControllerTest {

    @Autowired
    private MockMvc mvc;

    private void send(String json, ResultAssertions assertions) throws Exception {
        assertions.apply(mvc.perform(post("/api/admin/ast")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)));
    }

    @FunctionalInterface
    private interface ResultAssertions {
        void apply(ResultActions actions) throws Exception;
    }

    @Test
    void rendersTheTreeOfAFormula() throws Exception {
        send("{\"input\":\"(P = Q)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.symbol").value("(P = Q)"))
                .andExpect(jsonPath("$.tree").value(containsString("Comparative_Formula ="))));
    }

    @Test
    void rendersTheTreeOfATerm() throws Exception {
        send("{\"input\":\"+(P, Q)\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.tree").value(containsString("Operation +"))));
    }

    @Test
    void reportsAnError() throws Exception {
        send("{\"input\":\"(P = Q\"}", r -> r
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.error").isNotEmpty()));
    }
}
