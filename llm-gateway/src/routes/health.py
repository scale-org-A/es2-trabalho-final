from fastapi import APIRouter

from src.core.constants import SERVICE_NAME
from src.models import HealthResponse

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse)
async def health() -> HealthResponse:
    return HealthResponse(service=SERVICE_NAME, status="UP")
