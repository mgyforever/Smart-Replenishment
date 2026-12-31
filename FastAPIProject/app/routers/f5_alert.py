"""F5 预警中心 · 四类判定算法路由（负责人：马晓俊毅 20243066）。

契约见 docs/CODING_GUIDE.md §9.6：
- POST /algo/v1/alert/evaluate

Day 0 占位骨架：本文件由 F5 负责人实现，模型放 app/core/schemas_f5.py。
"""
from fastapi import APIRouter, Depends

from app.core.security import verify_token

router = APIRouter(
    prefix="/algo/v1/alert",
    tags=["f5-alert"],
    dependencies=[Depends(verify_token)],
)
