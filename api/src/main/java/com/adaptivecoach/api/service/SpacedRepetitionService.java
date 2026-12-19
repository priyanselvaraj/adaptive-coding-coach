package com.adaptivecoach.api.service;

import com.adaptivecoach.api.model.ReviewRating;
import com.adaptivecoach.api.model.SolutionEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

@Service
public class SpacedRepetitionService {

    public void applyReview(SolutionEntity solution, ReviewRating rating, Instant now) {
        double ef = solution.getEaseFactor().doubleValue();
        int reps = solution.getRepetitions();
        int interval = solution.getIntervalDays();
        int mastery = solution.getMasteryScore();

        switch (rating) {
            case AGAIN -> {
                reps = 0;
                interval = 1;
                ef = Math.max(1.30, ef - 0.20);
                mastery = Math.max(10, mastery - 20);
            }
            case HARD -> {
                reps += 1;
                interval = Math.max(1, (int) Math.round(interval * 1.2));
                ef = Math.max(1.30, ef - 0.15);
                mastery = Math.min(100, mastery + 5);
            }
            case GOOD -> {
                if (reps == 0) interval = 1;
                else if (reps == 1) interval = 6;
                else interval = (int) Math.round(interval * ef);
                reps += 1;
                mastery = Math.min(100, mastery + 12);
            }
            case EASY -> {
                if (reps == 0) interval = 4;
                else if (reps == 1) interval = 10;
                else interval = (int) Math.round(interval * ef * 1.3);
                reps += 1;
                ef = Math.min(3.00, ef + 0.15);
                mastery = Math.min(100, mastery + 20);
            }
        }

        solution.setEaseFactor(BigDecimal.valueOf(ef).setScale(2, RoundingMode.HALF_UP));
        solution.setRepetitions(reps);
        solution.setIntervalDays(interval);
        solution.setMasteryScore(mastery);
        solution.setLastReviewedAt(now);
        solution.setNextReviewAt(now.plus(interval, ChronoUnit.DAYS));
        solution.setUpdatedAt(now);
    }
}
