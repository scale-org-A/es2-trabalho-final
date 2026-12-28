from dataclasses import dataclass
from typing import Protocol


@dataclass(frozen=True, slots=True)
class ProviderResult:
    model: str
    content: str
    tokens_used: int
    duration_ms: int


class LlmProvider(Protocol):
    async def generate(
        self,
        *,
        model: str,
        prompt: str,
        temperature: float,
        max_tokens: int,
    ) -> ProviderResult: ...
