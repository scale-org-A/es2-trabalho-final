from functools import cached_property, lru_cache

from pydantic import Field, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    server_host: str = "0.0.0.0"
    server_port: int = 8082

    litellm_provider: str = "ollama"
    litellm_api_base: str | None = "http://ollama:11434"
    litellm_api_key: str | None = None
    litellm_request_timeout_seconds: float = Field(default=60.0, gt=0)
    default_model: str = "llama3"
    llm_allowed_models: str = "llama3"
    llm_max_concurrent_requests: int = Field(default=4, ge=1, le=100)
    llm_warmup_enabled: bool = True

    otel_traces_endpoint: str | None = None
    tracing_sampling_probability: float = Field(default=1.0, ge=0.0, le=1.0)
    deployment_environment: str = "local"

    ollama_auto_pull_model: bool = True
    ollama_pull_timeout_seconds: float = Field(default=900.0, gt=0)

    eureka_url: str = "http://name-server:8761/eureka"
    eureka_instance_host: str = "llm-gateway"
    eureka_heartbeat_interval_seconds: float = Field(default=30.0, gt=0)

    @cached_property
    def allowed_models(self) -> frozenset[str]:
        return frozenset(
            model.strip() for model in self.llm_allowed_models.split(",") if model.strip()
        )

    @model_validator(mode="after")
    def validate_default_model(self) -> "Settings":
        if self.default_model not in self.allowed_models:
            raise ValueError("DEFAULT_MODEL must be present in LLM_ALLOWED_MODELS")
        if self.litellm_provider.lower() == "ollama" and not self.litellm_api_base:
            raise ValueError("LITELLM_API_BASE is required when LITELLM_PROVIDER=ollama")
        return self


@lru_cache
def get_settings() -> Settings:
    return Settings()
