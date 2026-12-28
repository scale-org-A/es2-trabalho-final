from typing import Annotated

from fastapi import APIRouter, Depends

from src.models import ErrorResponse, GenerateRequest, GenerateResponse
from src.routes.dependencies import get_llm_service
from src.services.llm_service import LlmService

router = APIRouter(prefix="/llm", tags=["llm"])


@router.post(
    "/generate",
    response_model=GenerateResponse,
    responses={
        422: {"model": ErrorResponse},
        503: {"model": ErrorResponse},
        504: {"model": ErrorResponse},
    },
)
async def generate(
    payload: GenerateRequest,
    service: Annotated[LlmService, Depends(get_llm_service)],
) -> GenerateResponse:
    return await service.generate(payload)
