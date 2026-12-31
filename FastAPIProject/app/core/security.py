"""算法服务内部鉴权：校验 Spring Boot 请求头 X-Algo-Token。"""
import os
import secrets

from fastapi import Header, HTTPException, status


def _expected_token() -> str:
    return os.getenv("ALGO_TOKEN", "dev-algo-token")


def verify_token(x_algo_token: str | None = Header(default=None, alias="X-Algo-Token")) -> None:
    """校验 X-Algo-Token（常量时间比较）；不认 JWT、不认用户。"""
    if not x_algo_token or not secrets.compare_digest(x_algo_token, _expected_token()):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="invalid X-Algo-Token")
