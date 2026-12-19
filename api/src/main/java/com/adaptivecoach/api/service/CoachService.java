package com.adaptivecoach.api.service;

import com.adaptivecoach.api.dto.CoachDtos.*;
import com.adaptivecoach.api.model.*;
import com.adaptivecoach.api.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CoachService {

    private static final Pattern GITHUB_REPO_PATTERN =
            Pattern.compile("^(?:https?://github\\.com/)?([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(?:\\.git|/.*)?$");

    private final SolutionRepository solutionRepository;
    private final SolutionCritiqueRepository critiqueRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final SpacedRepetitionService spacedRepetitionService;
    private final ObjectMapper objectMapper;
    private final RestClient llmClient;
    private final RestClient githubClient;

    public CoachService(
            SolutionRepository solutionRepository,
            SolutionCritiqueRepository critiqueRepository,
            ReviewLogRepository reviewLogRepository,
            SpacedRepetitionService spacedRepetitionService,
            ObjectMapper objectMapper,
            @Value("${coach.llm.base-url:http://127.0.0.1:8001}") String llmBaseUrl
    ) {
        this.solutionRepository = solutionRepository;
        this.critiqueRepository = critiqueRepository;
        this.reviewLogRepository = reviewLogRepository;
        this.spacedRepetitionService = spacedRepetitionService;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(30000);

        this.llmClient = RestClient.builder()
                .baseUrl(llmBaseUrl)
                .requestFactory(factory)
                .build();

        this.githubClient = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("User-Agent", "adaptive-coding-coach/0.1")
                .build();
    }

    @Transactional
    public SyncResultResponse syncGitHubRepo(SyncRepoRequest req) {
        Matcher m = GITHUB_REPO_PATTERN.matcher(req.repoUrl().trim());
        if (!m.matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid GitHub repository URL or owner/repo: " + req.repoUrl());
        }
        String owner = m.group(1);
        String repo = m.group(2);
        String repoSlug = owner + "/" + repo;
        int limit = req.maxFiles() != null ? Math.min(Math.max(req.maxFiles(), 1), 60) : 25;

        JsonNode treeRoot;
        try {
            String treeJson = githubClient.get()
                    .uri("https://api.github.com/repos/{owner}/{repo}/git/trees/HEAD?recursive=1", owner, repo)
                    .retrieve()
                    .body(String.class);
            treeRoot = objectMapper.readTree(treeJson);
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to fetch GitHub repository tree for " + repoSlug + ": " + ex.getMessage(),
                    ex);
        }

        JsonNode treeArray = treeRoot.path("tree");
        if (!treeArray.isArray()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected GitHub tree response");
        }

        List<String> javaPaths = new ArrayList<>();
        for (JsonNode node : treeArray) {
            if ("blob".equals(node.path("type").asText())) {
                String path = node.path("path").asText();
                if (path.endsWith(".java")) {
                    javaPaths.add(path);
                    if (javaPaths.size() >= limit) break;
                }
            }
        }

        List<SolutionResponse> imported = new ArrayList<>();
        for (String path : javaPaths) {
            try {
                String rawUrl = "https://raw.githubusercontent.com/" + owner + "/" + repo + "/HEAD/" + encodePathSegments(path);
                String code = githubClient.get().uri(rawUrl).retrieve().body(String.class);
                if (code == null || code.isBlank()) continue;
                SolutionEntity saved = upsertSolution(
                        repoSlug,
                        path,
                        PatternClassifier.deriveProblemTitle(path),
                        PatternClassifier.inferPattern(path, code),
                        "MEDIUM",
                        code);
                imported.add(toSolutionResponse(saved));
            } catch (Exception ignored) {
                // Skip individual unreadable raw blobs so partial sync succeeds
            }
        }

        return new SyncResultResponse(repoSlug, imported.size(), imported);
    }

    @Transactional
    public SolutionResponse submitSolution(SubmitSolutionRequest req) {
        String repo = (req.repoSource() != null && !req.repoSource().isBlank()) ? req.repoSource().trim() : "manual";
        String path = (req.filePath() != null && !req.filePath().isBlank())
                ? req.filePath().trim()
                : req.problemTitle().trim().replaceAll("\\s+", "") + ".java";
        String pattern = (req.dsaPattern() != null && !req.dsaPattern().isBlank())
                ? req.dsaPattern().trim()
                : PatternClassifier.inferPattern(path, req.sourceCode());
        String difficulty = (req.difficulty() != null && !req.difficulty().isBlank())
                ? req.difficulty().trim().toUpperCase(Locale.ROOT)
                : "MEDIUM";

        SolutionEntity saved = upsertSolution(repo, path, req.problemTitle().trim(), pattern, difficulty, req.sourceCode());
        return toSolutionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SolutionResponse> listSolutions(String pattern, String search) {
        String pFilter = pattern != null ? pattern.trim().toLowerCase(Locale.ROOT) : "";
        String q = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        return solutionRepository.findAllByOrderByNextReviewAtAscIdAsc().stream()
                .filter(s -> pFilter.isEmpty() || s.getDsaPattern().toLowerCase(Locale.ROOT).equals(pFilter))
                .filter(s -> q.isEmpty()
                        || s.getProblemTitle().toLowerCase(Locale.ROOT).contains(q)
                        || s.getDsaPattern().toLowerCase(Locale.ROOT).contains(q)
                        || s.getFilePath().toLowerCase(Locale.ROOT).contains(q))
                .map(this::toSolutionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SolutionResponse> listDueDrills() {
        return solutionRepository
                .findByNextReviewAtLessThanEqualOrderByMasteryScoreAscNextReviewAtAsc(Instant.now())
                .stream()
                .map(this::toSolutionResponse)
                .toList();
    }

    @Transactional
    public SolutionResponse recordReview(Long solutionId, ReviewRating rating) {
        SolutionEntity solution = solutionRepository.findById(solutionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solution not found: " + solutionId));
        int prevInterval = solution.getIntervalDays();
        spacedRepetitionService.applyReview(solution, rating, Instant.now());
        SolutionEntity saved = solutionRepository.save(solution);

        ReviewLogEntity log = new ReviewLogEntity();
        log.setSolution(saved);
        log.setRating(rating);
        log.setPreviousIntervalDays(prevInterval);
        log.setNewIntervalDays(saved.getIntervalDays());
        reviewLogRepository.save(log);

        return toSolutionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PatternMasteryResponse> getPatternMastery() {
        List<SolutionEntity> all = solutionRepository.findAll();
        Instant now = Instant.now();
        Map<String, List<SolutionEntity>> grouped = new LinkedHashMap<>();
        for (SolutionEntity s : all) {
            grouped.computeIfAbsent(s.getDsaPattern(), k -> new ArrayList<>()).add(s);
        }

        List<PatternMasteryResponse> results = new ArrayList<>();
        for (Map.Entry<String, List<SolutionEntity>> entry : grouped.entrySet()) {
            List<SolutionEntity> items = entry.getValue();
            double avg = items.stream().mapToInt(SolutionEntity::getMasteryScore).average().orElse(0.0);
            int due = (int) items.stream().filter(s -> !s.getNextReviewAt().isAfter(now)).count();
            String label = avg < 55.0 ? "WEAK_FOCUS" : (avg < 80.0 ? "DEVELOPING" : "STRONG");
            results.add(new PatternMasteryResponse(
                    entry.getKey(),
                    items.size(),
                    Math.round(avg * 10.0) / 10.0,
                    due,
                    label));
        }

        results.sort(Comparator.comparingDouble(PatternMasteryResponse::averageMastery));
        return results;
    }

    @Transactional
    public CritiqueResponse critiqueSolution(Long solutionId) {
        SolutionEntity solution = solutionRepository.findById(solutionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solution not found: " + solutionId));

        LlmCritiquePayload payload = new LlmCritiquePayload(
                solution.getId(),
                solution.getProblemTitle(),
                solution.getDsaPattern(),
                solution.getSourceCode(),
                solution.getLanguage());

        CritiqueResponse llmResult;
        try {
            llmResult = llmClient.post()
                    .uri("/api/v1/critique")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(CritiqueResponse.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "LLM evaluator service unreachable or failed: " + ex.getMessage(),
                    ex);
        }

        if (llmResult == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from LLM evaluator");
        }

        SolutionCritiqueEntity entity = critiqueRepository.findBySolutionId(solutionId).orElseGet(SolutionCritiqueEntity::new);
        entity.setSolution(solution);
        entity.setModelName(llmResult.modelName());
        entity.setTimeComplexity(llmResult.timeComplexity());
        entity.setSpaceComplexity(llmResult.spaceComplexity());
        entity.setDetectedPattern(llmResult.detectedPattern());
        entity.setCodeQualityScore(llmResult.codeQualityScore());
        entity.setEdgeCasesJson(serializeEdgeCases(llmResult.edgeCases()));
        entity.setImprovementNotes(llmResult.improvementNotes());
        entity.setFollowUpProblem(llmResult.followUpProblem());
        critiqueRepository.save(entity);

        return llmResult;
    }

    @Transactional(readOnly = true)
    public CritiqueResponse getCachedCritique(Long solutionId) {
        SolutionCritiqueEntity entity = critiqueRepository.findBySolutionId(solutionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Critique not found for solution: " + solutionId));
        return new CritiqueResponse(
                solutionId,
                entity.getModelName(),
                entity.getTimeComplexity(),
                entity.getSpaceComplexity(),
                entity.getDetectedPattern(),
                entity.getCodeQualityScore(),
                deserializeEdgeCases(entity.getEdgeCasesJson()),
                entity.getImprovementNotes(),
                entity.getFollowUpProblem());
    }

    private SolutionEntity upsertSolution(
            String repoSource,
            String filePath,
            String problemTitle,
            String dsaPattern,
            String difficulty,
            String sourceCode
    ) {
        SolutionEntity entity = solutionRepository.findByRepoSourceAndFilePath(repoSource, filePath)
                .orElseGet(SolutionEntity::new);
        entity.setRepoSource(repoSource);
        entity.setFilePath(filePath);
        entity.setProblemTitle(problemTitle);
        entity.setDsaPattern(dsaPattern);
        entity.setDifficulty(difficulty);
        entity.setSourceCode(sourceCode);
        entity.setUpdatedAt(Instant.now());
        return solutionRepository.save(entity);
    }

    private static String encodePathSegments(String path) {
        String[] segments = path.split("/");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) sb.append('/');
            sb.append(URLEncoder.encode(segments[i], StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return sb.toString();
    }

    private String serializeEdgeCases(List<String> items) {
        try {
            return objectMapper.writeValueAsString(items != null ? items : List.of());
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private List<String> deserializeEdgeCases(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private SolutionResponse toSolutionResponse(SolutionEntity s) {
        boolean due = !s.getNextReviewAt().isAfter(Instant.now());
        return new SolutionResponse(
                s.getId(),
                s.getRepoSource(),
                s.getFilePath(),
                s.getProblemTitle(),
                s.getLanguage(),
                s.getDsaPattern(),
                s.getDifficulty(),
                s.getSourceCode(),
                s.getMasteryScore(),
                s.getEaseFactor().doubleValue(),
                s.getIntervalDays(),
                s.getRepetitions(),
                s.getLastReviewedAt(),
                s.getNextReviewAt(),
                due);
    }
}
