"""F2 智能补货建议 · Pydantic 模型（负责人：孟远 20243067）。

契约见 docs/CODING_GUIDE.md §9.6 与阶段三设计稿 5.2.5；字段名一律 lowerCamelCase。
在冻结模型之上只增不改：SuggestItem 增加 sigma / sampleWeeks（解释栏与落库快照用），
SkuInput 增加可选 categoryDailyAvg（冷启动“同店型同品类日均”，缺省时回退到自身历史）。
"""
from __future__ import annotations

from datetime import date
from typing import Literal

from pydantic import BaseModel, Field


class ParamIn(BaseModel):
    leadTimeDays: int = Field(ge=0, le=30)
    serviceLevel: float = Field(gt=0, lt=1)
    moq: float = Field(gt=0)
    cartonQty: float = Field(gt=0)
    avgWindowDays: int = Field(default=28, ge=7, le=56)
    safetyDays: int | None = Field(default=None, ge=0, le=30)


class HistoryPoint(BaseModel):
    date: date
    qty: float


class EventIn(BaseModel):
    date: date
    eventType: Literal["PROMO", "GROUP_MEAL", "HOLIDAY"]
    upliftFactor: float = Field(default=1.0, gt=0, le=3)


class BatchInfo(BaseModel):
    earliestExpiryDate: date | None = None
    earliestBatchQty: float = Field(default=0, ge=0)


class SkuInput(BaseModel):
    skuId: int
    history: list[HistoryPoint]
    events: list[EventIn] = []
    param: ParamIn
    availableQty: float = Field(ge=0)
    inTransitQty: float = Field(default=0, ge=0)
    batchInfo: BatchInfo = BatchInfo()
    categoryDailyAvg: float | None = Field(default=None, ge=0)


class SuggestRequest(BaseModel):
    storeId: int
    sugDate: date
    skus: list[SkuInput]


class SuggestItem(BaseModel):
    skuId: int
    forecastQty: float
    lowerQty: float
    upperQty: float
    forecastMethod: str  # HW / WMA / AVG4 / COLD_START
    safetyStock: float
    targetStock: float
    netDemand: float
    suggestQty: float
    suggestMin: float
    suggestMax: float
    confidence: Literal["高", "中", "低"]
    constraintNote: str
    sigma: float = 0.0
    sampleWeeks: int = 0


class SuggestResponse(BaseModel):
    items: list[SuggestItem]


class BacktestSample(BaseModel):
    date: date
    actual: float
    pred: float


class BacktestItem(BaseModel):
    skuId: int
    samples: list[BacktestSample]


class BacktestRequest(BaseModel):
    items: list[BacktestItem]


class BacktestResultItem(BaseModel):
    skuId: int
    mape: float | None
    bias: float | None
    sampleCount: int


class BacktestResponse(BaseModel):
    items: list[BacktestResultItem]
