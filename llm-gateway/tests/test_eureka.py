import json
import logging

import httpx
import pytest

from src.core.config import Settings
from src.infrastructure.eureka import EurekaRegistration


@pytest.mark.asyncio
async def test_registers_and_deregisters_expected_eureka_instance() -> None:
    requests: list[httpx.Request] = []

    def handler(request: httpx.Request) -> httpx.Response:
        requests.append(request)
        return httpx.Response(204)

    settings = Settings(
        server_port=8082,
        eureka_url="http://name-server:8761/eureka",
        eureka_instance_host="llm-gateway",
    )
    transport = httpx.MockTransport(handler)

    async with httpx.AsyncClient(transport=transport) as client:
        registration = EurekaRegistration(client, settings, logging.getLogger("test"))
        await registration.start()
        await registration.stop()

    assert requests[0].method == "POST"
    assert requests[0].url.path == "/eureka/apps/LLM-GATEWAY"
    payload = json.loads(requests[0].content)
    instance = payload["instance"]
    assert instance["app"] == "LLM-GATEWAY"
    assert instance["instanceId"] == "llm-gateway:llm-gateway:8082"
    assert instance["healthCheckUrl"] == "http://llm-gateway:8082/health"

    assert requests[-1].method == "DELETE"
    assert requests[-1].url.path == (
        "/eureka/apps/LLM-GATEWAY/llm-gateway:llm-gateway:8082"
    )
