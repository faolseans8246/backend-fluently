from fastapi import APIRouter, Header, HTTPException

from app.core.config import settings
from app.schemas.ai_context import AiUserContextRequest

router = APIRouter()
user_context_store: dict[str, dict] = {}


def validate_service_key(service_key: str | None) -> None:
    if service_key != settings.spring_service_key:
        raise HTTPException(status_code=401, detail="Invalid service key")


@router.get("/health")
def health() -> dict:
    return {"status": "ok", "service": settings.app_name}


@router.post("/context/sync")
def sync_context(payload: AiUserContextRequest, x_service_key: str | None = Header(default=None)) -> dict:
    validate_service_key(x_service_key)
    user_context_store[payload.userId] = payload.model_dump()
    return {
        "status": "synced",
        "message": "User context accepted for AI workflows",
        "data": payload.model_dump(),
    }