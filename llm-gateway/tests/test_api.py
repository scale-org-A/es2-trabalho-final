import logging

import httpx
import pytest

from src.core.config import Settings
from src.main import create_app
from src.providers.base import ProviderResult


class FakeProvider:
    def __init__(self) -> None:
        self.calls: list[dict[str, object]] = []

    async def generate(self, **kwargs: object) -> ProviderResult:
        self.calls.append(dict(kwargs))
        return ProviderResult(
            model=str(kwargs["model"]),
            content="Resposta de teste.",
            tokens_used=12,
            duration_ms=25,
        )


class FakeProvisioner:
    def __init__(self) -> None:
        self.prepared_models: list[str] = []

    async def ensure_model(self, model: str, *, allow_pull: bool) -> None:
        self.prepared_models.append(model)


class FakeDiscovery:
    def __init__(self, client: httpx.AsyncClient, settings: Settings, logger: logging.Logger) -> None:
        self.started = False

    async def start(self) -> None:
        self.started = True

    async def stop(self) -> None:
        self.started = False


@pytest.fixture
def provider() -> FakeProvider:
    return FakeProvider()


@pytest.fixture
def provisioner() -> FakeProvisioner:
    return FakeProvisioner()


@pytest.fixture
def app(provider: FakeProvider, provisioner: FakeProvisioner):
    settings = Settings(default_model="llama3", llm_allowed_models="llama3")
    return create_app(
        settings=settings,
        provider=provider,
        provisioner=provisioner,
        discovery_factory=FakeDiscovery,
    )


@pytest.mark.asyncio
async def test_startup_prepares_and_warms_current_model(
    app, provisioner: FakeProvisioner, provider: FakeProvider
) -> None:
    async with app.router.lifespan_context(app):
        assert provisioner.prepared_models == ["llama3"]
        assert provider.calls == [
            {
                "model": "llama3",
                "prompt": "Responda apenas OK.",
                "temperature": 0.0,
                "max_tokens": 1,
            }
        ]


@pytest.mark.asyncio
async def test_health(app) -> None:
    async with app.router.lifespan_context(app):
        transport = httpx.ASGITransport(app=app)
        async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
            response = await client.get("/health")

    assert response.status_code == 200
    assert response.json() == {"service": "llm-gateway", "status": "UP"}


@pytest.mark.asyncio
async def test_generate_uses_contract_and_correlation_id(app) -> None:
    async with app.router.lifespan_context(app):
        transport = httpx.ASGITransport(app=app)
        async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
            response = await client.post(
                "/v1/llm/generate",
                headers={"X-Correlation-Id": "test-correlation"},
                json={
                    "model": "llama3",
                    "prompt": "Olá",
                    "temperature": 0.7,
                    "maxTokens": 800,
                },
            )

    assert response.status_code == 200
    assert response.headers["X-Correlation-Id"] == "test-correlation"
    assert response.json() == {
        "model": "llama3",
        "content": "Resposta de teste.",
        "tokensUsed": 12,
        "durationMs": 25,
    }


@pytest.mark.asyncio
async def test_rejects_model_outside_allow_list(app) -> None:
    async with app.router.lifespan_context(app):
        transport = httpx.ASGITransport(app=app)
        async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
            response = await client.post(
                "/v1/llm/generate",
                json={"model": "untrusted-model", "prompt": "Olá"},
            )

    assert response.status_code == 422
    assert response.json()["code"] == "VALIDATION_ERROR"


@pytest.mark.asyncio
async def test_validation_error_uses_global_shape(app) -> None:
    async with app.router.lifespan_context(app):
        transport = httpx.ASGITransport(app=app)
        async with httpx.AsyncClient(transport=transport, base_url="http://test") as client:
            response = await client.post("/v1/llm/generate", json={"prompt": ""})

    body = response.json()
    assert response.status_code == 422
    assert body["service"] == "llm-gateway"
    assert body["code"] == "VALIDATION_ERROR"
    assert "correlationId" in body
