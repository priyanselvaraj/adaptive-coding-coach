from __future__ import annotations

from typing import Optional
from pydantic import BaseModel, Field


class CritiqueRequest(BaseModel):
    solution_id: Optional[int] = Field(default=None, alias="solutionId")
    problem_title: str = Field(alias="problemTitle")
    dsa_pattern: str = Field(alias="dsaPattern")
    source_code: str = Field(alias="sourceCode")
    language: str = "Java"

    model_config = {"populate_by_name": True}


class CritiqueResponse(BaseModel):
    solution_id: Optional[int] = Field(default=None, alias="solutionId")
    model_name: str = Field(alias="modelName")
    time_complexity: str = Field(alias="timeComplexity")
    space_complexity: str = Field(alias="spaceComplexity")
    detected_pattern: str = Field(alias="detectedPattern")
    code_quality_score: int = Field(alias="codeQualityScore")
    edge_cases: list[str] = Field(alias="edgeCases")
    improvement_notes: str = Field(alias="improvementNotes")
    follow_up_problem: str = Field(alias="followUpProblem")

    model_config = {"populate_by_name": True}
