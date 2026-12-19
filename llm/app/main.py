from __future__ import annotations

from fastapi import FastAPI

from .evaluator import evaluate_solution
from .models import CritiqueRequest, CritiqueResponse

app = FastAPI(
    title="Adaptive Coding Interview Coach — LLM Evaluator",
    version="0.1.0",
    description="Analyzes Java DSA solutions for time/space complexity, missed edge cases, and follow-up drills.",
)


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/api/v1/critique", response_model=CritiqueResponse)
async def critique(req: CritiqueRequest) -> CritiqueResponse:
    return await evaluate_solution(req)
