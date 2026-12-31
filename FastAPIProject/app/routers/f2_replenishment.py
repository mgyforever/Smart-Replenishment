"""F2 智能补货建议 · 算法路由（负责人：孟远 20243067）。

契约见 docs/CODING_GUIDE.md §9.6（基线快照，算法口径见 §4.5 与阶段三 5.2）：
- POST /algo/v1/replenishment/suggest  每 SKU：预测 → σ → SS → S → QD → 取整/MOQ → 效期封顶 → 区间
- POST /algo/v1/replenishment/backtest 回测：MAPE（只统计 actual>0）/ Bias（Σ(pred−actual)/Σactual）

无状态、不连数据库、不记用户。计算逻辑全部写成模块内 `_xxx` 纯函数，便于 pytest 断言数值。
"""
from __future__ import annotations

import logging
import math
from datetime import date, timedelta
from statistics import NormalDist, stdev

from fastapi import APIRouter, Depends

from app.core.schemas_f2 import (
    BacktestRequest,
    BacktestResponse,
    BacktestResultItem,
    SkuInput,
    SuggestItem,
    SuggestRequest,
    SuggestResponse,
)
from app.core.security import verify_token

logger = logging.getLogger("algo.f2")

router = APIRouter(
    prefix="/algo/v1/replenishment",
    tags=["f2-replenishment"],
    dependencies=[Depends(verify_token)],
)

WINDOW_DAYS = 56          # 历史窗口：近 8 周 56 天（缺日补 0）
ALPHA = 0.3               # 指数平滑系数（A 类）
# z = Φ⁻¹(服务水平)：编码规范 §4.5 的表（阶段三 5.2.1 的 1.645 / 1.282 / 1.036 同源）
Z_TABLE = {0.85: 1.036, 0.90: 1.282, 0.95: 1.645, 0.975: 1.96, 0.99: 2.33}


# --------------------------------------------------------------------------- 基础工具
def _z(service_level: float) -> float:
    """服务水平 → 正态分位 z（常用档查表，其余按标准正态分位数取 3 位小数）。"""
    for level, z in Z_TABLE.items():
        if abs(service_level - level) < 1e-6:
            return z
    return round(NormalDist().inv_cdf(service_level), 3)


def _round(x: float, digits: int = 3) -> float:
    return round(float(x), digits)


def _fmt(x: float) -> str:
    s = f"{x:.3f}".rstrip("0").rstrip(".")
    return s if s else "0"


def _day_dates(sug_date: date) -> list[date]:
    """56 天窗口的日期（升序，最后一天 = sugDate - 1）。"""
    return [sug_date - timedelta(days=WINDOW_DAYS - i) for i in range(WINDOW_DAYS)]


def _series(sku: SkuInput, sug_date: date) -> list[float]:
    """把 history 铺成 56 天日序列：缺日补 0、剔负值、按日期对齐。"""
    by_date: dict[date, float] = {}
    for h in sku.history:
        by_date[h.date] = max(0.0, float(h.qty))
    return [float(by_date.get(d, 0.0)) for d in _day_dates(sug_date)]


def _week_chunks(series: list[float]) -> list[list[float]]:
    """按 7 天一周切成 8 块（由旧到新）。"""
    return [series[i * 7:(i + 1) * 7] for i in range(WINDOW_DAYS // 7)]


def _valid_weeks(series: list[float]) -> int:
    """有效周数 = 该周有任一天销量 > 0 的周数。"""
    return sum(1 for w in _week_chunks(series) if sum(w) > 0)


def _weekly_avg(series: list[float]) -> float:
    """有效周的周均销量（基本单位/周）。"""
    chunks = [w for w in _week_chunks(series) if sum(w) > 0]
    if not chunks:
        return 0.0
    return sum(sum(w) for w in chunks) / len(chunks)


def _max_zero_run(series: list[float]) -> int:
    """最长连续 0 销量天数（“无长期断货”判定：< 7 天）。"""
    best = cur = 0
    for q in series:
        if q <= 0:
            cur += 1
            best = max(best, cur)
        else:
            cur = 0
    return best


def _weekday_factors(series: list[float], dates: list[date]) -> list[float]:
    """星期因子（周一..周日）：各星期几日均 ÷ 总日均，限幅 [0.75, 1.35] 后归一化（均值 = 1）。"""
    overall = sum(series) / len(series) if series else 0.0
    if overall <= 0:
        return [1.0] * 7
    sums = [0.0] * 7
    cnt = [0] * 7
    for q, d in zip(series, dates):
        wd = d.weekday()
        sums[wd] += q
        cnt[wd] += 1
    factors = [1.0] * 7
    for wd in range(7):
        if cnt[wd]:
            factors[wd] = min(1.35, max(0.75, (sums[wd] / cnt[wd]) / overall))
    mean = sum(factors) / 7
    return [f / mean for f in factors] if mean > 0 else factors


def _event_factor(sku: SkuInput, sug_date: date) -> float:
    """目标日事件系数：事件日 == sugDate 的 upliftFactor 连乘（无事件 = 1.0）。"""
    ev = 1.0
    for e in sku.events:
        if e.date == sug_date:
            ev *= float(e.upliftFactor)
    return ev


# --------------------------------------------------------------------------- 预测（A/B/C/冷启动）
def _hw_level(series: list[float], dates: list[date], wf: list[float]) -> float:
    """A 类：去星期因子的日销量做指数平滑（α=0.3），返回最近的水平项。"""
    level: float | None = None
    for q, d in zip(series, dates):
        x = q / wf[d.weekday()]
        level = x if level is None else ALPHA * x + (1 - ALPHA) * level
    return level or 0.0


def _hw_residuals(series: list[float], dates: list[date], wf: list[float]) -> list[float]:
    """A 类一步预测残差（预测 d 用 d−1 之前的水平 × 星期因子）。"""
    res: list[float] = []
    level: float | None = None
    for q, d in zip(series, dates):
        x = q / wf[d.weekday()]
        if level is not None:
            res.append(q - level * wf[d.weekday()])
        level = x if level is None else ALPHA * x + (1 - ALPHA) * level
    return res


def _wma_from(series28: list[float]) -> float:
    """B 类：近 4 周加权移动平均（0.4/0.3/0.2/0.1，权重给周日均，由新到旧）。"""
    weeks = [sum(series28[28 - 7 * (k + 1): 28 - 7 * k]) / 7.0 for k in range(4)]
    return 0.4 * weeks[0] + 0.3 * weeks[1] + 0.2 * weeks[2] + 0.1 * weeks[3]


def _avg_from(series28: list[float]) -> float:
    """C 类：近 4 周均值（日）。"""
    return sum(series28) / 28.0


def _week_residuals(series: list[float], fn) -> list[float]:
    """B/C 类一步预测残差：第 i 天用前 28 天（4 周）预测。"""
    return [series[i] - fn(series[i - 28:i]) for i in range(28, WINDOW_DAYS)]


# --------------------------------------------------------------------------- 建议量
def _suggest_outcome(
    y: float,
    lo: float,
    hi: float,
    ss: float,
    lead_time_days: float,
    available: float,
    in_transit: float,
    carton_qty: float,
    moq: float,
    expiry_excess: float = 0.0,
) -> dict[str, float]:
    """核心公式（编码规范 §4.5 / 阶段三表 5.2-1）：S → QD → 取整 & MOQ → 效期扣减；区间用 lo/hi 复算。"""

    def one(v: float) -> tuple[float, float, float]:
        target = math.ceil(v * lead_time_days + ss - 1e-9)
        net = max(0.0, target - available - in_transit)
        if net <= 0:
            q = 0.0
        else:
            q = math.ceil(net / carton_qty - 1e-9) * carton_qty
            q = max(q, moq)
        q = max(0.0, q - expiry_excess)
        return float(target), float(net), float(q)

    target, net, q = one(y)
    _, _, q_min = one(lo)
    _, _, q_max = one(hi)
    return {
        "targetStock": target,
        "netDemand": net,
        "suggestQty": q,
        "suggestMin": q_min,
        "suggestMax": q_max,
    }


def _expiry_cap(sku: SkuInput, sug_date: date, daily_use: float) -> tuple[float, str | None]:
    """效期封顶：E = max(0, 最早到期批次可用量 − r × 日均用量)（r 为距最早到期日天数）。"""
    b = sku.batchInfo
    if b.earliestExpiryDate is None or b.earliestBatchQty <= 0:
        return 0.0, None
    r = max((b.earliestExpiryDate - sug_date).days, 0)
    usable = r * daily_use
    excess = max(0.0, float(b.earliestBatchQty) - usable)
    if excess <= 0:
        return 0.0, None
    note = (
        f"效期封顶：最早到期批次 {b.earliestExpiryDate.isoformat()} 可用 {_fmt(b.earliestBatchQty)}，"
        f"{r} 天内预计用 {_fmt(daily_use * r)}，扣减 {_fmt(excess)}"
    )
    return excess, note


def _build_item(sku: SkuInput, sug_date: date) -> SuggestItem:
    """单 SKU：预测 → σ → SS → S/QD/Q → 区间 → 置信度 / 约束说明。"""
    p = sku.param
    series = _series(sku, sug_date)
    dates = _day_dates(sug_date)
    valid_weeks = _valid_weeks(series)
    ev = _event_factor(sku, sug_date)
    notes: list[str] = []

    if valid_weeks < 4:
        method = "COLD_START"
        positives = [q for q in series if q > 0]
        own_daily = sum(positives) / len(positives) if positives else 0.0
        base = float(sku.categoryDailyAvg) if sku.categoryDailyAvg is not None else own_daily
        y = max(0.0, 0.9 * base)
        lo, hi = 0.7 * y, 1.3 * y
        sigma = stdev(positives) if len(positives) >= 2 else 0.0
        confidence = "低"
        notes.append("冷启动：有效周数不足 4 周，按同品类日均 × 0.9 估计")
    else:
        wavg = _weekly_avg(series)
        is_a = valid_weeks >= 8 and wavg >= 10.0 and _max_zero_run(series) < 7
        if is_a:
            method = "HW"
            wf = _weekday_factors(series, dates)
            level = _hw_level(series, dates, wf)
            y = max(0.0, level * wf[sug_date.weekday()] * ev)
            lo, hi = 0.75 * y, 1.25 * y
            res = _hw_residuals(series, dates, wf)
            sigma = stdev(res) if len(res) >= 7 else 0.0
        else:
            last28 = series[WINDOW_DAYS - 28:]
            if wavg >= 2.0:
                method = "WMA"
                fn = _wma_from
            else:
                method = "AVG4"
                fn = _avg_from
            y = max(0.0, fn(last28) * ev)
            lo, hi = 0.75 * y, 1.25 * y
            res = _week_residuals(series, fn)
            sigma = stdev(res) if len(res) >= 7 else 0.0
        confidence = "高" if valid_weeks >= 8 else "中"

    L = p.leadTimeDays
    z = _z(p.serviceLevel)
    ss = float(math.ceil(z * sigma * math.sqrt(L) - 1e-9)) if L > 0 else 0.0
    expiry_excess, expiry_note = _expiry_cap(sku, sug_date, y)

    out = _suggest_outcome(
        y, lo, hi, ss, float(L), float(sku.availableQty), float(sku.inTransitQty),
        float(p.cartonQty), float(p.moq), expiry_excess,
    )
    q = _round(out["suggestQty"])
    target = out["targetStock"]
    net = out["netDemand"]

    if net <= 0:
        notes.append("库存可覆盖到下次订货（净需求 0）")
    else:
        pre_cap = max(0.0, q + expiry_excess)
        if pre_cap >= float(p.moq):
            notes.append(f"已按箱规 {_fmt(p.cartonQty)} 取整；满足 MOQ {_fmt(p.moq)}")
        else:
            notes.append(f"已按箱规 {_fmt(p.cartonQty)} 取整")
    if expiry_note:
        notes.append(expiry_note)

    note = "；".join(notes)[:200]
    return SuggestItem(
        skuId=sku.skuId,
        forecastQty=_round(y),
        lowerQty=_round(lo),
        upperQty=_round(hi),
        forecastMethod=method,
        safetyStock=_round(ss),
        targetStock=_round(target),
        netDemand=_round(net),
        suggestQty=q,
        suggestMin=_round(out["suggestMin"]),
        suggestMax=_round(out["suggestMax"]),
        confidence=confidence,
        constraintNote=note,
        sigma=_round(sigma),
        sampleWeeks=valid_weeks,
    )


# --------------------------------------------------------------------------- 路由
@router.post("/suggest", response_model=SuggestResponse, summary="补货建议计算（单次批量，每 SKU 独立）")
def suggest(req: SuggestRequest) -> SuggestResponse:
    items = [_build_item(sku, req.sugDate) for sku in req.skus]
    logger.info("suggest storeId=%s sugDate=%s skus=%d items=%d", req.storeId, req.sugDate, len(req.skus), len(items))
    return SuggestResponse(items=items)


@router.post("/backtest", response_model=BacktestResponse, summary="回测：MAPE 与 Bias")
def backtest(req: BacktestRequest) -> BacktestResponse:
    results: list[BacktestResultItem] = []
    for item in req.items:
        samples = [s for s in item.samples if s.actual > 0]
        if not samples:
            results.append(BacktestResultItem(skuId=item.skuId, mape=None, bias=None, sampleCount=0))
            continue
        mape = sum(abs(s.actual - s.pred) / s.actual for s in samples) / len(samples)
        sum_actual = sum(s.actual for s in samples)
        bias = sum(s.pred - s.actual for s in samples) / sum_actual if sum_actual > 0 else 0.0
        results.append(
            BacktestResultItem(
                skuId=item.skuId, mape=round(mape, 4), bias=round(bias, 4), sampleCount=len(samples)
            )
        )
    return BacktestResponse(items=results)
