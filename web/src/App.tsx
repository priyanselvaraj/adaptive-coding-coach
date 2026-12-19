import { useEffect, useMemo, useState } from "react";
import {
  Brain,
  Code2,
  GitBranch,
  Plus,
  RefreshCw,
  Sparkles,
  Target,
} from "lucide-react";
import { coachApi } from "./api";
import type {
  Critique,
  PatternMastery,
  ReviewRating,
  Solution,
} from "./types";

const SAMPLE_JAVA = `class Solution {
    public int lengthOfLongestSubstring(String s) {
        Set<Character> window = new HashSet<>();
        int left = 0, best = 0;
        for (int right = 0; right < s.length(); right++) {
            while (window.contains(s.charAt(right))) {
                window.remove(s.charAt(left++));
            }
            window.add(s.charAt(right));
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
}`;

export function App() {
  const [repoUrl, setRepoUrl] = useState("https://github.com/priyanselvaraj/LeetCode-Solutions");
  const [solutions, setSolutions] = useState<Solution[]>([]);
  const [dueDrills, setDueDrills] = useState<Solution[]>([]);
  const [mastery, setMastery] = useState<PatternMastery[]>([]);
  const [selected, setSelected] = useState<Solution | null>(null);
  const [critique, setCritique] = useState<Critique | null>(null);

  const [patternFilter, setPatternFilter] = useState("");
  const [search, setSearch] = useState("");
  const [busy, setBusy] = useState(false);
  const [critiquing, setCritiquing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function refreshAll() {
    setError(null);
    try {
      const [solList, dueList, masteryList] = await Promise.all([
        coachApi.listSolutions(patternFilter || undefined, search || undefined),
        coachApi.listDueDrills(),
        coachApi.getPatternMastery(),
      ]);
      setSolutions(solList);
      setDueDrills(dueList);
      setMastery(masteryList);
      if (solList.length > 0 && !selected) {
        setSelected(solList[0]);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load data");
    }
  }

  useEffect(() => {
    void refreshAll();
  }, [patternFilter]);

  useEffect(() => {
    if (!selected) {
      setCritique(null);
      return;
    }
    coachApi
      .getCachedCritique(selected.id)
      .then(setCritique)
      .catch(() => setCritique(null));
  }, [selected?.id]);

  async function handleSyncGitHub() {
    setBusy(true);
    setError(null);
    try {
      const res = await coachApi.syncRepo(repoUrl, 25);
      await refreshAll();
      if (res.solutions.length > 0) setSelected(res.solutions[0]);
    } catch (err) {
      setError(err instanceof Error ? err.message : "GitHub sync failed");
    } finally {
      setBusy(false);
    }
  }

  async function handleAddSample() {
    setBusy(true);
    setError(null);
    try {
      const sol = await coachApi.submitSolution(
        "Longest Substring Without Repeating Characters",
        SAMPLE_JAVA
      );
      await refreshAll();
      setSelected(sol);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to add sample");
    } finally {
      setBusy(false);
    }
  }

  async function handleReview(id: number, rating: ReviewRating) {
    setError(null);
    try {
      const updated = await coachApi.reviewSolution(id, rating);
      setSelected(updated);
      await refreshAll();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Review failed");
    }
  }

  async function handleCritique() {
    if (!selected) return;
    setCritiquing(true);
    setError(null);
    try {
      const result = await coachApi.critiqueSolution(selected.id);
      setCritique(result);
    } catch (err) {
      setError(err instanceof Error ? err.message : "LLM critique failed");
    } finally {
      setCritiquing(false);
    }
  }

  const weakTopics = useMemo(
    () => mastery.filter((m) => m.statusLabel === "WEAK_FOCUS" || m.dueCount > 0),
    [mastery]
  );

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-icon">
            <Brain size={22} />
          </div>
          <div>
            <h1>Adaptive Coding Interview Coach</h1>
            <p>GitHub Java Solutions Sync, SM-2 Spaced Repetition &amp; LLM Complexity Critic</p>
          </div>
        </div>

        <div className="sync-bar">
          <input
            className="control-input"
            value={repoUrl}
            onChange={(e) => setRepoUrl(e.target.value)}
            placeholder="https://github.com/owner/LeetCode-Solutions"
          />
          <button className="btn btn-primary" disabled={busy} onClick={() => void handleSyncGitHub()}>
            <GitBranch size={15} />
            {busy ? "Syncing..." : "Sync GitHub Repo"}
          </button>
          <button className="btn" disabled={busy} onClick={() => void handleAddSample()}>
            <Plus size={15} />
            Add Sample
          </button>
          <button className="btn" onClick={() => void refreshAll()}>
            <RefreshCw size={15} />
          </button>
        </div>
      </header>

      {error && <div className="banner-error">{error}</div>}

      <section className="kpi-grid">
        <div className="card">
          <div className="card-label">Tracked Solutions</div>
          <div style={{ fontSize: "1.9rem", fontWeight: 800 }}>{solutions.length}</div>
          <div style={{ color: "var(--muted)", fontSize: "0.84rem" }}>
            {mastery.length} DSA pattern(s) classified
          </div>
        </div>

        <div className="card">
          <div className="card-label">Drills Due Now</div>
          <div style={{ fontSize: "1.9rem", fontWeight: 800, color: dueDrills.length > 0 ? "#fde047" : "#6ee7b7" }}>
            {dueDrills.length}
          </div>
          <div style={{ color: "var(--muted)", fontSize: "0.84rem" }}>
            Scheduled by SM-2 spaced repetition
          </div>
        </div>

        <div className="card">
          <div className="card-label">Weak / Priority Topics</div>
          <div style={{ fontSize: "1.1rem", fontWeight: 700 }}>
            {weakTopics.length > 0 ? weakTopics[0].pattern : "All caught up"}
          </div>
          <div style={{ color: "var(--muted)", fontSize: "0.84rem", marginTop: 4 }}>
            {weakTopics.length} pattern(s) need practice
          </div>
        </div>
      </section>

      {mastery.length > 0 && (
        <section className="card" style={{ marginBottom: 20 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 12 }}>
            <Target size={18} color="#a78bfa" />
            <h3 style={{ margin: 0, fontSize: "1rem" }}>DSA Pattern Mastery (Weakest First)</h3>
          </div>
          <div className="kpi-grid" style={{ marginBottom: 0 }}>
            {mastery.map((m) => (
              <div
                key={m.pattern}
                className="card"
                style={{ background: "var(--panel-2)", cursor: "pointer" }}
                onClick={() => setPatternFilter(patternFilter === m.pattern ? "" : m.pattern)}
              >
                <div style={{ display: "flex", justifyContent: "space-between", gap: 8 }}>
                  <strong>{m.pattern}</strong>
                  <span className={`badge status-${m.statusLabel}`}>{m.averageMastery}%</span>
                </div>
                <div style={{ color: "var(--muted)", fontSize: "0.78rem", marginTop: 4 }}>
                  {m.solvedCount} solved • {m.dueCount} due
                </div>
                <div className="mastery-bar-bg">
                  <div className="mastery-bar-fill" style={{ width: `${m.averageMastery}%` }} />
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="main-split">
        <div className="card">
          <div style={{ display: "flex", gap: 8, marginBottom: 12, flexWrap: "wrap" }}>
            <input
              className="control-input"
              style={{ flex: 1, minWidth: 180 }}
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter") void refreshAll();
              }}
              placeholder="Search problem title, pattern, or file path..."
            />
            {patternFilter && (
              <button className="btn" onClick={() => setPatternFilter("")}>
                Clear: {patternFilter}
              </button>
            )}
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Problem</th>
                  <th>Pattern</th>
                  <th>Mastery</th>
                  <th>Interval</th>
                </tr>
              </thead>
              <tbody>
                {solutions.length === 0 ? (
                  <tr>
                    <td colSpan={4} style={{ color: "var(--muted)", textAlign: "center", padding: 24 }}>
                      No solutions tracked yet. Click <strong>Sync GitHub Repo</strong> to import Java
                      solutions from <code>LeetCode-Solutions</code>, or click <strong>Add Sample</strong>.
                    </td>
                  </tr>
                ) : (
                  solutions.map((s) => (
                    <tr
                      key={s.id}
                      className={selected?.id === s.id ? "selected-row" : ""}
                      onClick={() => setSelected(s)}
                    >
                      <td>
                        <strong>{s.problemTitle}</strong>
                        <div style={{ color: "var(--muted)", fontSize: "0.78rem" }}>{s.filePath}</div>
                      </td>
                      <td>
                        <span className="badge badge-accent">{s.dsaPattern}</span>
                      </td>
                      <td>{s.masteryScore}%</td>
                      <td>
                        {s.dueForReview ? (
                          <span className="badge status-WEAK_FOCUS">Due now</span>
                        ) : (
                          `${s.intervalDays}d`
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <aside className="card">
          {!selected ? (
            <p style={{ color: "var(--muted)" }}>
              Select a solution to practice SM-2 drill review and inspect AI complexity &amp; edge-case feedback.
            </p>
          ) : (
            <>
              <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 6 }}>
                <Code2 size={18} color="#38bdf8" />
                <h3 style={{ margin: 0, fontSize: "1rem" }}>{selected.problemTitle}</h3>
              </div>
              <div style={{ color: "var(--muted)", fontSize: "0.82rem", marginBottom: 10 }}>
                {selected.dsaPattern} • Mastery: {selected.masteryScore}% • Ease: {selected.easeFactor}
              </div>

              <pre className="code-box">{selected.sourceCode}</pre>

              <div className="card-label" style={{ marginTop: 14 }}>
                Log Spaced-Repetition Drill Rating
              </div>
              <div className="rating-row">
                {(["AGAIN", "HARD", "GOOD", "EASY"] as ReviewRating[]).map((r) => (
                  <button key={r} className="btn" onClick={() => void handleReview(selected.id, r)}>
                    {r}
                  </button>
                ))}
              </div>

              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: 14 }}>
                <div className="card-label" style={{ margin: 0 }}>
                  LLM Complexity &amp; Edge-Case Critique
                </div>
                <button className="btn btn-primary" disabled={critiquing} onClick={() => void handleCritique()}>
                  <Sparkles size={14} />
                  {critiquing ? "Evaluating..." : "Run Critique"}
                </button>
              </div>

              {critique && (
                <div style={{ marginTop: 12, fontSize: "0.88rem" }}>
                  <div style={{ display: "flex", flexWrap: "wrap", gap: 8, marginBottom: 10 }}>
                    <span className="badge badge-accent">Time: {critique.timeComplexity}</span>
                    <span className="badge badge-accent">Space: {critique.spaceComplexity}</span>
                    <span className="badge status-STRONG">Quality: {critique.codeQualityScore}/100</span>
                  </div>
                  <p style={{ margin: "0 0 10px", lineHeight: 1.5 }}>{critique.improvementNotes}</p>
                  <div className="card-label">Edge Cases to Check</div>
                  <ul style={{ margin: "4px 0 10px", paddingLeft: 18 }}>
                    {critique.edgeCases.map((ec, i) => (
                      <li key={i}>{ec}</li>
                    ))}
                  </ul>
                  <div className="card-label">Recommended Follow-Up Drill</div>
                  <strong>{critique.followUpProblem}</strong>
                </div>
              )}
            </>
          )}
        </aside>
      </section>
    </div>
  );
}
