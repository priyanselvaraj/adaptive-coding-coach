package com.adaptivecoach.api.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CoachControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void submitReviewAndComputePatternMastery() throws Exception {
        String body = """
                {
                  "repoSource": "priyanselvaraj/LeetCode-Solutions",
                  "filePath": "0322-coin-change.java",
                  "problemTitle": "Coin Change",
                  "difficulty": "MEDIUM",
                  "sourceCode": "class Solution { public int coinChange(int[] coins, int amount) { int[] dp = new int[amount + 1]; return dp[amount]; } }"
                }
                """;

        mockMvc.perform(post("/api/v1/solutions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dsaPattern").value("Dynamic Programming"))
                .andExpect(jsonPath("$.masteryScore").value(50));

        mockMvc.perform(get("/api/v1/drills/due"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/api/v1/solutions/1/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":\"GOOD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.masteryScore").value(62))
                .andExpect(jsonPath("$.repetitions").value(1));

        mockMvc.perform(get("/api/v1/patterns/mastery"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pattern").value("Dynamic Programming"))
                .andExpect(jsonPath("$[0].averageMastery").value(62.0));
    }
}
