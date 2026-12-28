from pydantic import BaseModel, ConfigDict, Field


class GenerateRequest(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    model: str | None = Field(default=None, min_length=1, max_length=128)
    prompt: str = Field(min_length=1, max_length=100_000)
    temperature: float = Field(default=0.7, ge=0, le=2)
    max_tokens: int = Field(default=800, alias="maxTokens", ge=1, le=32_768)


class GenerateResponse(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    model: str
    content: str
    tokens_used: int = Field(alias="tokensUsed", ge=0)
    duration_ms: int = Field(alias="durationMs", ge=0)
