from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.routes import router
from app.core.config import settings

app = FastAPI(title=settings.app_name, debug=settings.debug)
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.allowed_origins,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(router, prefix="/api/v1/ai", tags=["AI Integration"])


@app.get("/")
def root() -> dict:
    return {
        "service": settings.app_name,
        "mode": "AI-only service",
        "integration": "Spring Boot authenticates users and forwards AI context here.",
    }