"""FastAPI 算法服务入口（只做算法：无数据库、无状态；仅被 Spring Boot 带 X-Algo-Token 调用）。

路由归属（各成员只改自己的文件）：
- app/routers/f2_replenishment.py  F2 孟远      POST /algo/v1/replenishment/suggest、/backtest
- app/routers/f4_fefo.py           F4 罗肖辉    POST /algo/v1/inventory/fefo-allocate
- app/routers/f5_alert.py          F5 马晓俊毅  POST /algo/v1/alert/evaluate

本文件由 PM 维护，只做装配；接口契约见 docs/CODING_GUIDE.md §9.6。
"""
from fastapi import FastAPI

from app.routers import f2_replenishment, f4_fefo, f5_alert

APP_VERSION = "1.0.0"

app = FastAPI(
    title="Smart-Replenishment Algo",
    version=APP_VERSION,
    description="连锁餐饮智能补货系统 · 算法服务（无数据库、无状态；由 Spring Boot 调用）",
)

app.include_router(f2_replenishment.router)
app.include_router(f4_fefo.router)
app.include_router(f5_alert.router)


@app.get("/algo/health", tags=["health"], summary="健康检查（免 X-Algo-Token）")
def health() -> dict:
    return {"status": "ok", "version": APP_VERSION}
