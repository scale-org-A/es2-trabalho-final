import logging
from collections.abc import AsyncIterator, Callable
from contextlib import asynccontextmanager

import httpx
from fastapi import FastAPI

from src.core.config import Settings, get_settings
from src.core.constants import SERVICE_NAME
from src.core.errors import install_error_handlers
from src.core.middleware import CorrelationIdMiddleware
from src.core.telemetry import instrument_app
from src.infrastructure.discovery import ServiceDiscovery
from src.infrastructure.eureka import EurekaRegistration
from src.infrastructure.model_provisioning import ModelProvisioner, NoOpModelProvisioner
from src.infrastructure.ollama_models import OllamaModelProvisioner
from src.providers.base import LlmProvider
from src.providers.litellm import LiteLlmProvider
from src.routes.router import router
from src.services.llm_service import LlmService

DiscoveryFactory = Callable[[httpx.AsyncClient, Settings, logging.Logger], ServiceDiscovery]


def create_app(
    settings: Settings | None = None,
    provider: LlmProvider | None = None,
    provisioner: ModelProvisioner | None = None,
    discovery_factory: DiscoveryFactory = EurekaRegistration,
) -> FastAPI:
    resolved_settings = settings or get_settings()
    logger = logging.getLogger(SERVICE_NAME)

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncIterator[None]:
        logging.basicConfig(
            level=logging.INFO,
            format="%(asctime)s %(levelname)s %(name)s %(message)s",
        )
        client = httpx.AsyncClient(timeout=resolved_settings.litellm_request_timeout_seconds)
        active_provider = provider or LiteLlmProvider(
            provider=resolved_settings.litellm_provider,
            api_base=resolved_settings.litellm_api_base,
            api_key=resolved_settings.litellm_api_key,
            timeout_seconds=resolved_settings.litellm_request_timeout_seconds,
        )
        active_provisioner = provisioner or _create_model_provisioner(client, resolved_settings)
        service = LlmService(
            active_provider,
            active_provisioner,
            default_model=resolved_settings.default_model,
            allowed_models=resolved_settings.allowed_models,
            auto_pull_model=resolved_settings.ollama_auto_pull_model,
            max_concurrent_requests=resolved_settings.llm_max_concurrent_requests,
            warmup_enabled=resolved_settings.llm_warmup_enabled,
        )
        discovery = discovery_factory(client, resolved_settings, logger)
        discovery_started = False

        app.state.llm_service = service
        try:
            # Readiness is intentionally blocked until the default model is present.
            await service.prepare()
            await discovery.start()
            discovery_started = True
            logger.info("%s started on port %s", SERVICE_NAME, resolved_settings.server_port)
            yield
        finally:
            try:
                if discovery_started:
                    await discovery.stop()
            finally:
                await client.aclose()
                logger.info("%s stopped", SERVICE_NAME)

    app = FastAPI(
        title="LLM Gateway",
        version="0.1.0",
        description="Unified API for local language-model providers.",
        lifespan=lifespan,
    )
    app.state.settings = resolved_settings
    app.state.logger = logger
    app.add_middleware(CorrelationIdMiddleware)
    install_error_handlers(app)
    app.include_router(router)
    instrument_app(app, resolved_settings)
    return app


def _create_model_provisioner(
    client: httpx.AsyncClient,
    settings: Settings,
) -> ModelProvisioner:
    if settings.litellm_provider.lower() == "ollama":
        return OllamaModelProvisioner(
            client,
            settings.litellm_api_base or "",
            settings.ollama_pull_timeout_seconds,
        )
    return NoOpModelProvisioner()


app = create_app()
