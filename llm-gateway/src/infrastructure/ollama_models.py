import asyncio

import httpx

from src.core.errors import ServiceError


class OllamaModelProvisioner:
    """Manages Ollama models only; inference is delegated to LiteLLM."""

    def __init__(self, client: httpx.AsyncClient, base_url: str, pull_timeout: float) -> None:
        base_url = base_url.rstrip("/")
        self._client = client
        self._tags_url = f"{base_url}/api/tags"
        self._pull_url = f"{base_url}/api/pull"
        self._pull_timeout = pull_timeout
        self._known_models: set[str] = set()
        self._pull_lock = asyncio.Lock()

    async def ensure_model(self, model: str, *, allow_pull: bool) -> None:
        if self._is_known(model):
            return
        await self._refresh_models()
        if self._is_known(model):
            return
        if not allow_pull:
            raise self._model_unavailable(model)

        async with self._pull_lock:
            await self._refresh_models()
            if self._is_known(model):
                return
            await self._pull_model(model)
            self._known_models.add(model)

    async def _refresh_models(self) -> None:
        try:
            response = await self._client.get(self._tags_url)
            response.raise_for_status()
            payload = response.json()
            self._known_models = {
                item["name"] for item in payload.get("models", []) if item.get("name")
            }
        except (httpx.HTTPError, ValueError, TypeError) as exc:
            raise self._ollama_unavailable(None) from exc

    async def _pull_model(self, model: str) -> None:
        try:
            response = await self._client.post(
                self._pull_url,
                json={"model": model, "stream": False},
                timeout=self._pull_timeout,
            )
            response.raise_for_status()
            if response.json().get("status") != "success":
                raise ValueError("Ollama did not confirm a successful model pull")
        except httpx.TimeoutException as exc:
            raise ServiceError(
                status_code=504,
                code="TIMEOUT",
                message="O download do modelo excedeu o tempo limite.",
                details={"provider": "ollama", "model": model},
            ) from exc
        except (httpx.HTTPError, ValueError) as exc:
            raise self._ollama_unavailable(model) from exc

    def _is_known(self, requested: str) -> bool:
        requested_base = requested.removesuffix(":latest")
        return any(name.removesuffix(":latest") == requested_base for name in self._known_models)

    @staticmethod
    def _model_unavailable(model: str) -> ServiceError:
        return ServiceError(
            status_code=503,
            code="LLM_UNAVAILABLE",
            message="O modelo local não está disponível.",
            details={"provider": "ollama", "model": model},
        )

    @staticmethod
    def _ollama_unavailable(model: str | None) -> ServiceError:
        details = {"provider": "ollama"}
        if model:
            details["model"] = model
        return ServiceError(
            status_code=503,
            code="LLM_UNAVAILABLE",
            message="O Ollama não está disponível.",
            details=details,
        )
