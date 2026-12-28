from fastapi import APIRouter

from src.routes.generation import router as generation_router
from src.routes.health import router as health_router

router = APIRouter()
router.include_router(health_router)
router.include_router(generation_router, prefix="/v1")
