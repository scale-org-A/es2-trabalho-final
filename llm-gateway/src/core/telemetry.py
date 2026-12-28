from threading import Lock

from fastapi import FastAPI
from opentelemetry import trace
from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter
from opentelemetry.instrumentation.fastapi import FastAPIInstrumentor
from opentelemetry.instrumentation.httpx import HTTPXClientInstrumentor
from opentelemetry.sdk.resources import DEPLOYMENT_ENVIRONMENT, SERVICE_NAME, Resource
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import BatchSpanProcessor
from opentelemetry.sdk.trace.sampling import TraceIdRatioBased

from src.core.config import Settings

_lock = Lock()
_provider: TracerProvider | None = None
_httpx_instrumented = False


def instrument_app(app: FastAPI, settings: Settings) -> None:
    """Export FastAPI and HTTPX spans when an OTLP collector is configured."""
    if not settings.otel_traces_endpoint:
        return

    provider = _get_or_create_provider(settings)
    FastAPIInstrumentor.instrument_app(app, tracer_provider=provider)

    global _httpx_instrumented
    with _lock:
        if not _httpx_instrumented:
            HTTPXClientInstrumentor().instrument(tracer_provider=provider)
            _httpx_instrumented = True


def _get_or_create_provider(settings: Settings) -> TracerProvider:
    global _provider
    with _lock:
        if _provider is None:
            resource = Resource.create(
                {
                    SERVICE_NAME: "llm-gateway",
                    DEPLOYMENT_ENVIRONMENT: settings.deployment_environment,
                }
            )
            _provider = TracerProvider(
                resource=resource,
                sampler=TraceIdRatioBased(settings.tracing_sampling_probability),
            )
            _provider.add_span_processor(
                BatchSpanProcessor(
                    OTLPSpanExporter(endpoint=settings.otel_traces_endpoint)
                )
            )
            trace.set_tracer_provider(_provider)
        return _provider
