package com.adaptivecoach.api.service;

import static org.junit.jupiter.api.Assertions.*;

import com.adaptivecoach.api.model.ReviewRating;
import com.adaptivecoach.api.model.SolutionEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SpacedRepetitionServiceTest {

    @Test
    void sm2AdvancesOnGoodAndResetsOnAgain() {
        SpacedRepetitionService sr = new SpacedRepetitionService();
        SolutionEntity sol = new SolutionEntity();
        Instant now = Instant.parse("2026-12-19T12:00:00Z");

        sr.applyReview(sol, ReviewRating.GOOD, now);
        assertEquals(1, sol.getRepetitions());
        assertEquals(1, sol.getIntervalDays());
        assertEquals(62, sol.getMasteryScore());

        sr.applyReview(sol, ReviewRating.GOOD, now);
        assertEquals(2, sol.getRepetitions());
        assertEquals(6, sol.getIntervalDays());

        sr.applyReview(sol, ReviewRating.AGAIN, now);
        assertEquals(0, sol.getRepetitions());
        assertEquals(1, sol.getIntervalDays());
    }

    @Test
    void classifiesDynamicProgrammingAndSlidingWindow() {
        assertEquals(
                "Dynamic Programming",
                PatternClassifier.inferPattern("0322-coin-change.java", "int[] dp = new int[amount + 1];"));
        assertEquals(
                "Sliding Window",
                PatternClassifier.inferPattern("0003-longest-substring.java", "int left = 0; // sliding window"));
        assertEquals(
                "Coin Change",
                PatternClassifier.deriveProblemTitle("0322-coin-change.java"));
    }
}
