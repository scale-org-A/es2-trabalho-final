import asyncio

from src.core.errors import ServiceError
from src.infrastructure.model_provisioning import ModelProvisioner
from src.models import GenerateRequest, GenerateResponse
from src.providers.base import LlmProvider


class LlmService:
    def __init__(
        self,
        provider: LlmProvider,
        provisioner: ModelProvisioner,
        *,
        default_model: str,
        allowed_models: frozenset[str],
        auto_pull_model: bool,
        max_concurrent_requests: int,
        warmup_enabled: bool,
    ) -> None:
        self._provider = provider
        self._provisioner = provisioner
        self._default_model = default_model
        self._allowed_models = allowed_models
        self._auto_pull_model = auto_pull_model
        self._capacity = asyncio.Semaphore(max_concurrent_requests)
        self._warmup_enabled = warmup_enabled

    async def prepare(self) -> None:
        """Ensure the required default model exists before the API becomes ready."""
        await self._provisioner.ensure_model(
            self._default_model,
            allow_pull=self._auto_pull_model,
        )
        if self._warmup_enabled:
            await self._provider.generate(
                model=self._default_model,
                prompt="Responda apenas OK.",
                temperature=0.0,
                max_tokens=1,
            )

    async def generate(self, request: GenerateRequest) -> GenerateResponse:
        model = request.model or self._default_model
        if not self._is_allowed(model):
            raise ServiceError(
                status_code=422,
                code="VALIDATION_ERROR",
                message="O modelo solicitado não está autorizado.",
                details={"model": model},
            )

        async with self._capacity:
            await self._provisioner.ensure_model(model, allow_pull=self._auto_pull_model)
            result = await self._provider.generate(
                model=model,
                prompt=request.prompt,
                temperature=request.temperature,
                max_tokens=request.max_tokens,
            )

        return GenerateResponse(
            model=result.model,
            content=result.content,
            tokensUsed=result.tokens_used,
            durationMs=result.duration_ms,
        )

    def _is_allowed(self, requested: str) -> bool:
        requested_base = requested.removesuffix(":latest")
        return any(
            allowed.removesuffix(":latest") == requested_base
            for allowed in self._allowed_models
        )
