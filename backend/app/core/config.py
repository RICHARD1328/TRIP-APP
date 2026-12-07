from typing import List

from pydantic import model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

_DEV_JWT_SECRET = "dev_secret_key_tripdirect_987654321_super_secure_key"


class Settings(BaseSettings):
    PROJECT_NAME: str = "TripDirect Backend"
    API_V1_STR: str = "/api/v1"

    # "development" (default) or "production"
    ENVIRONMENT: str = "development"

    DATABASE_URL: str = "sqlite:///./tripdirect.db"
    JWT_SECRET_KEY: str = _DEV_JWT_SECRET
    JWT_ALGORITHM: str = "HS256"
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 60

    # Comma-separated list of allowed CORS origins, or "*" (native Android
    # clients do not use CORS, so production can safely be restrictive).
    CORS_ORIGINS: str = "*"

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore"
    )

    @model_validator(mode="after")
    def _prepare(self):
        # Hosts such as Render/Heroku hand out postgres:// URLs, which
        # SQLAlchemy 2.x no longer accepts.
        if self.DATABASE_URL.startswith("postgres://"):
            self.DATABASE_URL = self.DATABASE_URL.replace("postgres://", "postgresql://", 1)
        if self.ENVIRONMENT.lower() == "production":
            if self.JWT_SECRET_KEY == _DEV_JWT_SECRET or len(self.JWT_SECRET_KEY) < 32:
                raise ValueError(
                    "JWT_SECRET_KEY must be set to a unique value of at least 32 characters in production."
                )
        return self

    @property
    def cors_origins_list(self) -> List[str]:
        raw = self.CORS_ORIGINS.strip()
        if raw == "*":
            return ["*"]
        return [o.strip() for o in raw.split(",") if o.strip()]


settings = Settings()
