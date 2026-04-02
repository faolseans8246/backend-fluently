from os import getenv


class Settings:
    app_name = getenv("APP_NAME", "Fluently AI Service")
    debug = getenv("DEBUG", "False").lower() == "true"
    host = getenv("AI_SERVICE_HOST", "0.0.0.0")
    port = int(getenv("AI_SERVICE_PORT", "8000"))
    spring_service_key = getenv("AI_SERVICE_KEY_MAIN_SYSTEM", "fluently-internal-key")
    allowed_origins = [origin.strip() for origin in getenv(
        "AI_ALLOWED_ORIGINS", "http://localhost:1111,http://localhost:5173"
    ).split(",") if origin.strip()]


settings = Settings()