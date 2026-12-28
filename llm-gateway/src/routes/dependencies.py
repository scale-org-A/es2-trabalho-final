from fastapi import Request

from src.services.llm_service import LlmService


def get_llm_service(request: Request) -> LlmService:
    return request.app.state.llm_service
