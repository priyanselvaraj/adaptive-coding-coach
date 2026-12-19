package com.adaptivecoach.api.dto;

import com.adaptivecoach.api.model.ReviewRating;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public final class CoachDtos {
    private CoachDtos() {}

    public record SyncRepoRequest(
            @NotBlank String repoUrl,
            Integer maxFiles
    ) {}

    public record SubmitSolutionRequest(
            String repoSource,
            String filePath,
            @NotBlank String problemTitle,
            String dsaPattern,
            String difficulty,
            @NotBlank String sourceCode
    ) {}

    public record ReviewRequest(@NotNull ReviewRating rating) {}

    public record SolutionResponse(
            Long id,
            String repoSource,
            String filePath,
            String problemTitle,
            String language,
            String dsaPattern,
            String difficulty,
            String sourceCode,
            int masteryScore,
            double easeFactor,
            int intervalDays,
            int repetitions,
            Instant lastReviewedAt,
            Instant nextReviewAt,
            boolean dueForReview
    ) {}

    public record CritiqueResponse(
            Long solutionId,
            String modelName,
            String timeComplexity,
            String spaceComplexity,
            String detectedPattern,
            int codeQualityScore,
            List<String> edgeCases,
            String improvementNotes,
            String followUpProblem
    ) {}

    public record PatternMasteryResponse(
            String pattern,
            int solvedCount,
            double averageMastery,
            int dueCount,
            String statusLabel
    ) {}

    public record SyncResultResponse(
            String repoSource,
            int filesImported,
            List<SolutionResponse> solutions
    ) {}

    public record LlmCritiquePayload(
            Long solutionId,
            String problemTitle,
            String dsaPattern,
            String sourceCode,
            String language
    ) {}
}
