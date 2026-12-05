package com.example.mandi.controller;

import com.example.mandi.service.PriceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the /api endpoints to prevent regressions.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AskControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void mandisEndpointReturnsList() throws Exception {
        mockMvc.perform(get("/api/mandis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void cropsEndpointReturnsList() throws Exception {
        mockMvc.perform(get("/api/crops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void askMultiWithMultipleCropsReturnsOk() throws Exception {
        String body = objectMapper.writeValueAsString(new AskRequest(
                "potato, tomato and cabbage in Pune", "en", "Pune", 50.0));
        mockMvc.perform(post("/api/ask-multi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.results").isArray());
    }

    @Test
    void askMultiWithNoCropReturnsNoCrop() throws Exception {
        String body = objectMapper.writeValueAsString(new AskRequest(
                "hello world", "en", "Pune", 50.0));
        mockMvc.perform(post("/api/ask-multi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("no_crop"));
    }

    @Test
    void askSingleCropReturnsOk() throws Exception {
        String body = objectMapper.writeValueAsString(new AskRequest(
                "onion price Pune", "en", "Pune", 50.0));
        mockMvc.perform(post("/api/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    private record AskRequest(String text, String lang, String base, Double maxKm) {
    }
}
