package com.adaptivecoach.api.controller;

import com.adaptivecoach.api.dto.CoachDtos.*;
import com.adaptivecoach.api.service.CoachService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CoachController {

    private final CoachService coachService;

    public CoachController(CoachService coachService) {
        this.coachService = coachService;
    }

    @PostMapping("/repos/sync")
    public SyncResultResponse syncRepo(@Valid @RequestBody SyncRepoRequest req) {
        return coachService.syncGitHubRepo(req);
    }

    @PostMapping("/solutions")
    @ResponseStatus(HttpStatus.CREATED)
    public SolutionResponse submitSolution(@Valid @RequestBody SubmitSolutionRequest req) {
        return coachService.submitSolution(req);
    }

    @GetMapping("/solutions")
    public List<SolutionResponse> listSolutions(
            @RequestParam(required = false) String pattern,
            @RequestParam(required = false) String search
    ) {
        return coachService.listSolutions(pattern, search);
    }

    @GetMapping("/drills/due")
    public List<SolutionResponse> listDueDrills() {
        return coachService.listDueDrills();
    }

    @PostMapping("/solutions/{solutionId}/review")
    public SolutionResponse reviewSolution(
            @PathVariable Long solutionId,
            @Valid @RequestBody ReviewRequest req
    ) {
        return coachService.recordReview(solutionId, req.rating());
    }

    @PostMapping("/solutions/{solutionId}/critique")
    public CritiqueResponse critiqueSolution(@PathVariable Long solutionId) {
        return coachService.critiqueSolution(solutionId);
    }

    @GetMapping("/solutions/{solutionId}/critique")
    public CritiqueResponse getCachedCritique(@PathVariable Long solutionId) {
        return coachService.getCachedCritique(solutionId);
    }

    @GetMapping("/patterns/mastery")
    public List<PatternMasteryResponse> getPatternMastery() {
        return coachService.getPatternMastery();
    }
}
