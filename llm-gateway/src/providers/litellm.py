import os
from collections.abc import Awaitable, Callable
from time import perf_counter
from typing import Any

# Avoid an internet fetch during module import; the package ships a local map.
os.environ.setdefault("LITELLM_LOCAL_MODEL_COST_MAP", "true")

from litellm import acompletion  # noqa: E402
from litellm.exceptions import APIConnectionError, APIError, RateLimitError, Timeout
from opentelemetry import trace

from src.core.errors import ServiceError
from src.providers.base import ProviderResult

Completion = Callable[..., Awaitable[Any]]


class LiteLlmProvider:
    """Provider-agnostic inference adapter backed by LiteLLM."""

    def __init__(
        self,
        *,
        provider: str,
        api_base: str | None,
        api_key: str | None,
        timeout_seconds: float,
        completion: Completion = acompletion,
    ) -> None:
        self._provider = provider.strip().rstrip("/")
        self._api_base = api_base
        self._api_key = api_key
        self._timeout_seconds = timeout_seconds
        self._completion = completion

    async def generate(
        self,
        *,
        model: str,
        prompt: str,
        temperature: float,
        max_tokens: int,
    ) -> ProviderResult:
        provider_prefix = f"{self._provider}/"
        litellm_model = model if model.startswith(provider_prefix) else f"{provider_prefix}{model}"
        request: dict[str, Any] = {
            "model": litellm_model,
            "messages": [{"role": "user", "content": prompt}],
            "temperature": temperature,
            "max_tokens": max_tokens,
            "timeout": self._timeout_seconds,
            "stream": False,
        }
        if self._api_base:
            request["api_base"] = self._api_base
        if self._api_key:
            request["api_key"] = self._api_key

        started = perf_counter()
        try:
            with trace.get_tracer(__name__).start_as_current_span("llm.generate") as span:
                span.set_attribute("gen_ai.system", self._provider)
                span.set_attribute("gen_ai.request.model", model)
                span.set_attribute("gen_ai.request.max_tokens", max_tokens)
                response = await self._completion(**request)
                content = response.choices[0].message.content or ""
                usage = getattr(response, "usage", None)
                tokens_used = int(getattr(usage, "total_tokens", 0) or 0)
                span.set_attribute("gen_ai.response.model", model)
                span.set_attribute("gen_ai.usage.total_tokens", tokens_used)
        except Timeout as exc:
            raise ServiceError(
                status_code=504,
                code="TIMEOUT",
                message="O modelo excedeu o tempo limite de resposta.",
                details={"provider": self._provider, "model": model},
            ) from exc
        except RateLimitError as exc:
            raise ServiceError(
                status_code=503,
                code="LLM_UNAVAILABLE",
                message="O provedor do modelo atingiu seu limite de requisições.",
                details={"provider": self._provider, "model": model},
            ) from exc
        except (APIConnectionError, APIError, ValueError, AttributeError, IndexError) as exc:
            raise ServiceError(
                status_code=503,
                code="LLM_UNAVAILABLE",
                message="O provedor do modelo não está disponível.",
                details={"provider": self._provider, "model": model},
            ) from exc

        return ProviderResult(
            model=model,
            content=content,
            tokens_used=tokens_used,
            duration_ms=int((perf_counter() - started) * 1000),
        )
