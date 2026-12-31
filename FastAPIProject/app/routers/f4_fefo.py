"""F4 收货验收与库存 · FEFO 出库推荐算法路由（负责人：罗肖辉 20243064）。

契约见 docs/CODING_GUIDE.md §9.6：
- POST /algo/v1/inventory/fefo-allocate

Day 0 占位骨架：本文件由 F4 负责人实现，模型放 app/core/schemas_f4.py。
"""
from fastapi import APIRouter, Depends

from app.core.security import verify_token

router = APIRouter(
    prefix="/algo/v1/inventory",
    tags=["f4-inventory"],
    dependencies=[Depends(verify_token)],
)
