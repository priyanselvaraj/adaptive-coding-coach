from __future__ import annotations

import json
import os
import re
from typing import Any

import httpx

from .models import CritiqueRequest, CritiqueResponse

SYSTEM_PROMPT = """You are a senior FAANG algorithms interviewer reviewing a candidate's Java LeetCode solution.
Return ONLY valid JSON with these exact keys:
{
  "timeComplexity": "e.g. O(n)",
  "spaceComplexity": "e.g. O(n)",
  "detectedPattern": "e.g. Sliding Window",
  "codeQualityScore": integer 1-100,
  "edgeCases": ["list of concrete missed or critical edge cases"],
  "improvementNotes": "concise optimization and readability feedback",
  "followUpProblem": "one harder follow-up interview drill problem"
}"""


FOLLOW_UP_MAP = {
    "Dynamic Programming": "Edit Distance / Burst Balloons (2D interval DP)",
    "Graphs & Traversal": "Word Ladder II / Alien Dictionary (Topological + BFS)",
    "Sliding Window": "Minimum Window Substring (shrinking variable window)",
    "Two Pointers": "Trapping Rain Water (O(1) space two-pointer invariant)",
    "Binary Search": "Median of Two Sorted Arrays (partition binary search)",
    "Trees & BST": "Serialize and Deserialize Binary Tree",
    "Backtracking": "N-Queens / Word Search II (Trie + backtracking)",
    "Heap / Priority Queue": "Find Median from Data Stream (dual heaps)",
    "Stack & Monotonic": "Largest Rectangle in Histogram (monotonic stack)",
    "Arrays & Hashing": "Subarray Sum Equals K (prefix sum + HashMap)",
}


def _heuristic_critique(req: CritiqueRequest, label: str = "heuristic-java-reviewer") -> CritiqueResponse:
    code = req.source_code
    lower = code.lower()

    # Estimate loop nesting depth crudely but reliably
    loop_count = len(re.findall(r"\b(for|while)\s*\(", lower))
    has_sort = "arrays.sort" in lower or "collections.sort" in lower
    has_dp = "dp[" in lower or "memo" in lower
    has_map_or_set = "hashmap" in lower or "hashset" in lower
    has_queue_or_stack = "queue" in lower or "deque" in lower or "stack" in lower
    has_recursion = len(re.findall(r"return\s+\w+\(", lower)) > 0

    if has_sort and loop_count <= 1:
        time_c = "O(n log n)"
    elif loop_count >= 2 and not has_dp and "sliding" not in req.dsa_pattern.lower():
        time_c = "O(n^2)"
    elif "binary search" in req.dsa_pattern.lower() or ("mid" in lower and "while" in lower):
        time_c = "O(log n)"
    elif loop_count == 1 or has_dp:
        time_c = "O(n)" if not ("dp[" in lower and "][" in lower) else "O(m * n)"
    elif has_recursion:
        time_c = "O(2^n)" if not has_dp else "O(n)"
    else:
        time_c = "O(n)"

    if has_dp and "][" in lower:
        space_c = "O(m * n)"
    elif has_dp or has_map_or_set or has_queue_or_stack or has_recursion:
        space_c = "O(n)"
    else:
        space_c = "O(1)"

    edge_cases: list[str] = []
    if "length == 0" not in lower and "isempty()" not in lower and "null" not in lower:
        edge_cases.append("Empty or null input array/string guard missing.")
    if "integer.max_value" not in lower and ("+" in code or "*" in code):
        edge_cases.append("Check for 32-bit integer overflow on large sums or mid = low + (high - low) / 2.")
    if "length == 1" not in lower and loop_count >= 1:
        edge_cases.append("Verify single-element and duplicate-value inputs.")
    if not edge_cases:
        edge_cases.append("Explicit boundary guards detected; verify negative values and extreme constraints.")

    score = 84
    if time_c == "O(n^2)" or time_c == "O(2^n)":
        score -= 16
    if len(edge_cases) >= 2:
        score -= 6
    if "system.out.print" in lower:
        score -= 5

    notes = (
        f"Estimated {time_c} time and {space_c} space for {req.problem_title} ({req.dsa_pattern}). "
        + (
            "Consider optimizing nested loops with hashing, two pointers, or memoization."
            if time_c in {"O(n^2)", "O(2^n)"}
            else "Complexity aligns well with standard interview expectations; verify boundary guards and helper naming."
        )
    )

    return CritiqueResponse(
        solutionId=req.solution_id,
        modelName=label,
        timeComplexity=time_c,
        spaceComplexity=space_c,
        detectedPattern=req.dsa_pattern,
        codeQualityScore=max(40, min(98, score)),
        edgeCases=edge_cases,
        improvementNotes=notes,
        followUpProblem=FOLLOW_UP_MAP.get(req.dsa_pattern, "LRU Cache (Design + HashMap + Doubly Linked List)"),
    )


def _extract_json(text: str) -> dict[str, Any]:
    cleaned = text.strip()
    if cleaned.startswith("```"):
        cleaned = re.sub(r"^```(?:json)?\s*|\s*```$", "", cleaned, flags=re.DOTALL)
    return json.loads(cleaned)


async def _call_gemini(req: CritiqueRequest, api_key: str, model: str) -> CritiqueResponse:
    url = f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
    prompt = f"Problem: {req.problem_title}\nPattern hint: {req.dsa_pattern}\n\n```java\n{req.source_code}\n```"
    payload = {
        "system_instruction": {"parts": [{"text": SYSTEM_PROMPT}]},
        "contents": [{"role": "user", "parts": [{"text": prompt}]}],
        "generationConfig": {"responseMimeType": "application/json", "temperature": 0.2},
    }
    async with httpx.AsyncClient(timeout=30.0) as client:
        resp = await client.post(url, params={"key": api_key}, json=payload)
        resp.raise_for_status()
        data = resp.json()
    parsed = _extract_json(data["candidates"][0]["content"]["parts"][0]["text"])
    return CritiqueResponse(solutionId=req.solution_id, modelName=f"gemini:{model}", **parsed)


async def _call_openai_compatible(
    req: CritiqueRequest, base_url: str, api_key: str, model: str, label: str
) -> CritiqueResponse:
    headers = {"Content-Type": "application/json"}
    if api_key:
        headers["Authorization"] = f"Bearer {api_key}"
    prompt = f"Problem: {req.problem_title}\nPattern hint: {req.dsa_pattern}\n\n```java\n{req.source_code}\n```"
    payload = {
        "model": model,
        "temperature": 0.2,
        "response_format": {"type": "json_object"},
        "messages": [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": prompt},
        ],
    }
    async with httpx.AsyncClient(timeout=45.0) as client:
        resp = await client.post(f"{base_url.rstrip('/')}/chat/completions", headers=headers, json=payload)
        resp.raise_for_status()
        data = resp.json()
    parsed = _extract_json(data["choices"][0]["message"]["content"])
    return CritiqueResponse(solutionId=req.solution_id, modelName=f"{label}:{model}", **parsed)


async def evaluate_solution(req: CritiqueRequest) -> CritiqueResponse:
    provider = os.getenv("LLM_PROVIDER", "auto").lower()
    gemini_key = os.getenv("GEMINI_API_KEY", "")
    openai_key = os.getenv("OPENAI_API_KEY", "")
    ollama_url = os.getenv("OLLAMA_BASE_URL", "")

    try:
        if provider == "gemini" or (provider == "auto" and gemini_key):
            if not gemini_key:
                return _heuristic_critique(req, "fallback(missing-gemini-key)")
            return await _call_gemini(req, gemini_key, os.getenv("GEMINI_MODEL", "gemini-2.5-flash"))

        if provider == "openai" or (provider == "auto" and openai_key):
            if not openai_key:
                return _heuristic_critique(req, "fallback(missing-openai-key)")
            return await _call_openai_compatible(
                req,
                os.getenv("OPENAI_BASE_URL", "https://api.openai.com/v1"),
                openai_key,
                os.getenv("OPENAI_MODEL", "gpt-4o-mini"),
                "openai",
            )

        if provider == "ollama" or (provider == "auto" and ollama_url):
            return await _call_openai_compatible(
                req,
                ollama_url or "http://localhost:11434/v1",
                "",
                os.getenv("OLLAMA_MODEL", "qwen2.5-coder:7b"),
                "ollama",
            )
    except Exception as exc:
        return _heuristic_critique(req, f"fallback({type(exc).__name__})")

    return _heuristic_critique(req)
