from datetime import datetime
from typing import Any

from pydantic import BaseModel, ConfigDict, Field


class HealthResponse(BaseModel):
    service: str
    status: str


class ErrorResponse(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    timestamp: datetime
    service: str
    code: str
    message: str
    correlation_id: str = Field(alias="correlationId")
    details: dict[str, Any] = Field(default_factory=dict)
