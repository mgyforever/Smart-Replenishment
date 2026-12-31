"""F2 智能补货建议 · 算法路由（负责人：孟远 20243067）。

契约见 docs/CODING_GUIDE.md §9.6：
- POST /algo/v1/replenishment/suggest
- POST /algo/v1/replenishment/backtest

Day 0 占位骨架：本文件由 F2 负责人实现，模型放 app/core/schemas_f2.py。
"""
from fastapi import APIRouter, Depends

from app.core.security import verify_token

router = APIRouter(
    prefix="/algo/v1/replenishment",
    tags=["f2-replenishment"],
    dependencies=[Depends(verify_token)],
)
