import httpx
import pytest

from src.infrastructure.ollama_models import OllamaModelProvisioner


@pytest.mark.asyncio
async def test_pulls_model_when_missing() -> None:
    calls: list[str] = []

    def handler(request: httpx.Request) -> httpx.Response:
        calls.append(request.url.path)
        if request.url.path == "/api/tags":
            return httpx.Response(200, json={"models": []})
        if request.url.path == "/api/pull":
            return httpx.Response(200, json={"status": "success"})
        return httpx.Response(404)

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        provisioner = OllamaModelProvisioner(client, "http://ollama:11434", 900)
        await provisioner.ensure_model("llama3", allow_pull=True)

    assert calls == ["/api/tags", "/api/tags", "/api/pull"]


@pytest.mark.asyncio
async def test_does_not_pull_model_when_already_present() -> None:
    calls: list[str] = []

    def handler(request: httpx.Request) -> httpx.Response:
        calls.append(request.url.path)
        return httpx.Response(200, json={"models": [{"name": "llama3:latest"}]})

    async with httpx.AsyncClient(transport=httpx.MockTransport(handler)) as client:
        provisioner = OllamaModelProvisioner(client, "http://ollama:11434", 900)
        await provisioner.ensure_model("llama3", allow_pull=True)

    assert calls == ["/api/tags"]
