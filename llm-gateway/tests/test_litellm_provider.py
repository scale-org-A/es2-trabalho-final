from types import SimpleNamespace

import pytest

from src.providers.litellm import LiteLlmProvider


@pytest.mark.asyncio
async def test_generation_is_delegated_to_litellm() -> None:
    captured: dict[str, object] = {}

    async def completion(**kwargs: object) -> object:
        captured.update(kwargs)
        return SimpleNamespace(
            choices=[SimpleNamespace(message=SimpleNamespace(content="Olá!"))],
            usage=SimpleNamespace(total_tokens=7),
        )

    provider = LiteLlmProvider(
        provider="ollama",
        api_base="http://ollama:11434",
        api_key=None,
        timeout_seconds=60,
        completion=completion,
    )
    result = await provider.generate(
        model="llama3", prompt="Olá", temperature=0.7, max_tokens=800
    )

    assert captured["model"] == "ollama/llama3"
    assert captured["api_base"] == "http://ollama:11434"
    assert captured["messages"] == [{"role": "user", "content": "Olá"}]
    assert result.content == "Olá!"
    assert result.tokens_used == 7
