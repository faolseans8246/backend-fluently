from pydantic import BaseModel, EmailStr


class AiUserContextRequest(BaseModel):
    userId: str
    email: EmailStr
    fullName: str
    level: str
    verified: bool
    roles: set[str]