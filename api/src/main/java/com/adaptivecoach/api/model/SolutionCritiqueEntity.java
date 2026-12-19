package com.adaptivecoach.api.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "solution_critiques")
public class SolutionCritiqueEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solution_id", nullable = false, unique = true)
    private SolutionEntity solution;

    @Column(name = "model_name", nullable = false, length = 120)
    private String modelName;

    @Column(name = "time_complexity", nullable = false, length = 64)
    private String timeComplexity;

    @Column(name = "space_complexity", nullable = false, length = 64)
    private String spaceComplexity;

    @Column(name = "detected_pattern", nullable = false, length = 64)
    private String detectedPattern;

    @Column(name = "code_quality_score", nullable = false)
    private int codeQualityScore;

    @Column(name = "edge_cases_json", nullable = false, columnDefinition = "TEXT")
    private String edgeCasesJson;

    @Column(name = "improvement_notes", nullable = false, columnDefinition = "TEXT")
    private String improvementNotes;

    @Column(name = "follow_up_problem", nullable = false, length = 255)
    private String followUpProblem;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public SolutionEntity getSolution() { return solution; }
    public void setSolution(SolutionEntity solution) { this.solution = solution; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public String getTimeComplexity() { return timeComplexity; }
    public void setTimeComplexity(String timeComplexity) { this.timeComplexity = timeComplexity; }
    public String getSpaceComplexity() { return spaceComplexity; }
    public void setSpaceComplexity(String spaceComplexity) { this.spaceComplexity = spaceComplexity; }
    public String getDetectedPattern() { return detectedPattern; }
    public void setDetectedPattern(String detectedPattern) { this.detectedPattern = detectedPattern; }
    public int getCodeQualityScore() { return codeQualityScore; }
    public void setCodeQualityScore(int codeQualityScore) { this.codeQualityScore = codeQualityScore; }
    public String getEdgeCasesJson() { return edgeCasesJson; }
    public void setEdgeCasesJson(String edgeCasesJson) { this.edgeCasesJson = edgeCasesJson; }
    public String getImprovementNotes() { return improvementNotes; }
    public void setImprovementNotes(String improvementNotes) { this.improvementNotes = improvementNotes; }
    public String getFollowUpProblem() { return followUpProblem; }
    public void setFollowUpProblem(String followUpProblem) { this.followUpProblem = followUpProblem; }
}
