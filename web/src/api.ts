import type {
  Critique,
  PatternMastery,
  ReviewRating,
  Solution,
  SyncResult,
} from "./types";

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "";

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: { "Content-Type": "application/json", ...init?.headers },
    ...init,
  });
  if (!res.ok) {
    const text = await res.text().catch(() => "");
    throw new Error(`${res.status} ${res.statusText}${text ? `: ${text}` : ""}`);
  }
  return (await res.json()) as T;
}

export const coachApi = {
  syncRepo: (repoUrl: string, maxFiles = 25) =>
    request<SyncResult>("/api/v1/repos/sync", {
      method: "POST",
      body: JSON.stringify({ repoUrl, maxFiles }),
    }),
  submitSolution: (problemTitle: string, sourceCode: string, dsaPattern?: string) =>
    request<Solution>("/api/v1/solutions", {
      method: "POST",
      body: JSON.stringify({ problemTitle, sourceCode, dsaPattern: dsaPattern || null }),
    }),
  listSolutions: (pattern?: string, search?: string) => {
    const params = new URLSearchParams();
    if (pattern) params.set("pattern", pattern);
    if (search) params.set("search", search);
    const q = params.toString();
    return request<Solution[]>(`/api/v1/solutions${q ? `?${q}` : ""}`);
  },
  listDueDrills: () => request<Solution[]>("/api/v1/drills/due"),
  getPatternMastery: () => request<PatternMastery[]>("/api/v1/patterns/mastery"),
  reviewSolution: (id: number, rating: ReviewRating) =>
    request<Solution>(`/api/v1/solutions/${id}/review`, {
      method: "POST",
      body: JSON.stringify({ rating }),
    }),
  critiqueSolution: (id: number) =>
    request<Critique>(`/api/v1/solutions/${id}/critique`, { method: "POST" }),
  getCachedCritique: async (id: number): Promise<Critique | null> => {
    const res = await fetch(`${API_BASE}/api/v1/solutions/${id}/critique`);
    if (res.status === 404) return null;
    if (!res.ok) throw new Error(`${res.status} ${res.statusText}`);
    return (await res.json()) as Critique;
  },
};
