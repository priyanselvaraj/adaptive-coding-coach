export type ReviewRating = "AGAIN" | "HARD" | "GOOD" | "EASY";

export interface Solution {
  id: number;
  repoSource: string;
  filePath: string;
  problemTitle: string;
  language: string;
  dsaPattern: string;
  difficulty: string;
  sourceCode: string;
  masteryScore: number;
  easeFactor: number;
  intervalDays: number;
  repetitions: number;
  lastReviewedAt: string | null;
  nextReviewAt: string;
  dueForReview: boolean;
}

export interface Critique {
  solutionId: number;
  modelName: string;
  timeComplexity: string;
  spaceComplexity: string;
  detectedPattern: string;
  codeQualityScore: number;
  edgeCases: string[];
  improvementNotes: string;
  followUpProblem: string;
}

export interface PatternMastery {
  pattern: string;
  solvedCount: number;
  averageMastery: number;
  dueCount: number;
  statusLabel: "WEAK_FOCUS" | "DEVELOPING" | "STRONG";
}

export interface SyncResult {
  repoSource: string;
  filesImported: number;
  solutions: Solution[];
}
