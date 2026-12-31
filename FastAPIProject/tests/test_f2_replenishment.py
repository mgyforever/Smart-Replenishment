"""F2 智能补货算法测试（负责人：孟远 20243067）。

断言口径：编码规范 §4.5 / 阶段三表 5.2-1 算例（西兰花 24/6/30/12、区间 10–18）与边界情形。
"""
from datetime import date, timedelta

from fastapi.testclient import TestClient

from app.main import app
from app.routers.f2_replenishment import _suggest_outcome, _wma_from, _z

client = TestClient(app)
HEADERS = {"X-Algo-Token": "dev-algo-token"}
SUG_DATE = date(2026, 12, 31)
HIST_END = date(2026, 12, 30)


def _history(days: int, base: float) -> list[dict]:
    return [
        {"date": (HIST_END - timedelta(days=days - 1 - i)).isoformat(), "qty": base}
        for i in range(days)
    ]


def _sku(sku_id: int = 101, days: int = 56, base: float = 30.0, available: float = 8.0,
         in_transit: float = 10.0, moq: float = 10.0, carton: float = 2.0, lead: int = 1,
         sl: float = 0.95, events: list | None = None, batch_info: dict | None = None,
         category_avg: float | None = None) -> dict:
    return {
        "skuId": sku_id,
        "history": _history(days, base),
        "events": events or [],
        "param": {"leadTimeDays": lead, "serviceLevel": sl, "moq": moq, "cartonQty": carton,
                  "avgWindowDays": 28},
        "availableQty": available,
        "inTransitQty": in_transit,
        "batchInfo": batch_info or {"earliestExpiryDate": None, "earliestBatchQty": 0},
        "categoryDailyAvg": category_avg,
    }


def _suggest(*skus: dict) -> dict:
    resp = client.post("/algo/v1/replenishment/suggest",
                       json={"storeId": 1, "sugDate": SUG_DATE.isoformat(), "skus": list(skus)},
                       headers=HEADERS)
    assert resp.status_code == 200, resp.text
    return resp.json()


# --------------------------------------------------------------------------- 基础
def test_requires_token() -> None:
    resp = client.post("/algo/v1/replenishment/suggest",
                       json={"storeId": 1, "sugDate": SUG_DATE.isoformat(), "skus": []})
    assert resp.status_code == 401


def test_z_table() -> None:
    assert _z(0.85) == 1.036
    assert _z(0.90) == 1.282
    assert _z(0.95) == 1.645
    assert _z(0.975) == 1.96
    assert _z(0.99) == 2.33


def test_canonical_example_quantities() -> None:
    """阶段三表 5.2-1 算例：y=24、SS=6、可用 8、在途 10、箱规 2、MOQ 10 → 30 / 12 / 12 / 10 / 18。"""
    out = _suggest_outcome(24, 18, 30, 6, 1, 8, 10, 2, 10, 0)
    assert out["targetStock"] == 30.0
    assert out["netDemand"] == 12.0
    assert out["suggestQty"] == 12.0
    assert out["suggestMin"] == 10.0
    assert out["suggestMax"] == 18.0


def test_wma_weights() -> None:
    # 四周周日均（由新到旧）10 / 20 / 30 / 40 → 0.4*10 + 0.3*20 + 0.2*30 + 0.1*40 = 20
    s28 = [40.0] * 7 + [30.0] * 7 + [20.0] * 7 + [10.0] * 7
    assert _wma_from(s28) == 20.0


# --------------------------------------------------------------------------- /suggest
def test_suggest_hw_constant_series() -> None:
    """56 天恒定 30 → A 类 HW，y=30、σ=0、SS=0、S=30、QD=12、Q=12，区间 [10, 20]。"""
    body = _suggest(_sku(base=30.0))
    item = body["items"][0]
    assert item["forecastMethod"] == "HW"
    assert item["confidence"] == "高"
    assert item["sampleWeeks"] == 8
    assert item["forecastQty"] == 30.0
    assert item["lowerQty"] == 22.5
    assert item["upperQty"] == 37.5
    assert item["sigma"] == 0.0
    assert item["safetyStock"] == 0.0
    assert item["targetStock"] == 30.0
    assert item["netDemand"] == 12.0
    assert item["suggestQty"] == 12.0
    assert item["suggestMin"] == 10.0
    assert item["suggestMax"] == 20.0


def test_suggest_safety_stock_formula_with_noise() -> None:
    """有波动时：SS = ⌈z·σ·√L⌉，且 Q 为箱规整数倍并 ≥ MOQ。"""
    import math

    hist = []
    for i in range(56):
        qty = 30.0 + 5.0 * ((i % 3) - 1)  # 25 / 30 / 35 波动
        hist.append({"date": (HIST_END - timedelta(days=55 - i)).isoformat(), "qty": qty})
    sku = _sku(base=30.0, lead=2)
    sku["history"] = hist
    item = _suggest(sku)["items"][0]
    assert item["sigma"] > 0
    expected_ss = math.ceil(1.645 * item["sigma"] * math.sqrt(2) - 1e-9)
    assert item["safetyStock"] == expected_ss
    assert item["suggestQty"] >= 10.0
    assert abs(item["suggestQty"] / 2.0 - round(item["suggestQty"] / 2.0)) < 1e-9
    assert item["suggestMin"] <= item["suggestQty"] <= item["suggestMax"]


def test_cold_start_low_confidence() -> None:
    """有效周数 < 4 → 冷启动：y = 同品类日均 × 0.9，区间 0.7y~1.3y，置信度低。"""
    item = _suggest(_sku(days=21, base=10.0, category_avg=12.0))["items"][0]
    assert item["forecastMethod"] == "COLD_START"
    assert item["confidence"] == "低"
    assert item["sampleWeeks"] == 3
    assert item["forecastQty"] == 10.8  # 0.9 × 12
    assert item["lowerQty"] == 7.56
    assert item["upperQty"] == 14.04
    assert "冷启动" in item["constraintNote"]


def test_wma_mid_confidence() -> None:
    """有效周数 4–7 → 中置信度，B 类 WMA（周均 ≥ 2）。"""
    item = _suggest(_sku(days=35, base=30.0))["items"][0]
    assert item["forecastMethod"] == "WMA"
    assert item["confidence"] == "中"
    assert item["sampleWeeks"] == 5
    assert item["forecastQty"] == 30.0


def test_stock_covered_returns_zero() -> None:
    item = _suggest(_sku(base=30.0, available=100.0, in_transit=0.0))["items"][0]
    assert item["suggestQty"] == 0.0
    assert item["suggestMin"] == 0.0
    assert item["suggestMax"] == 0.0
    assert "库存可覆盖" in item["constraintNote"]


def test_expiry_cap_reduces_suggest_qty() -> None:
    """最早到期批次 40 kg、r=1 天、日均 30 → 扣减 40−30=10 → Q 12−10=2。"""
    item = _suggest(_sku(base=30.0, batch_info={"earliestExpiryDate": "2027-01-01", "earliestBatchQty": 40.0}))["items"][0]
    assert item["suggestQty"] == 2.0
    assert "效期封顶" in item["constraintNote"]


def test_event_uplift_factor_applied() -> None:
    ev = [{"date": SUG_DATE.isoformat(), "eventType": "HOLIDAY", "upliftFactor": 1.5}]
    with_event = _suggest(_sku(base=30.0, events=ev))["items"][0]
    without = _suggest(_sku(base=30.0))["items"][0]
    assert without["forecastQty"] == 30.0
    assert with_event["forecastQty"] == 45.0


def test_multiple_skus_in_one_call() -> None:
    body = _suggest(_sku(sku_id=101, base=30.0), _sku(sku_id=102, days=21, base=10.0))
    assert [i["skuId"] for i in body["items"]] == [101, 102]


# --------------------------------------------------------------------------- /backtest
def test_backtest_mape_bias() -> None:
    resp = client.post(
        "/algo/v1/replenishment/backtest",
        json={"items": [{"skuId": 101, "samples": [
            {"date": "2026-12-01", "actual": 100, "pred": 90},
            {"date": "2026-12-02", "actual": 200, "pred": 220},
            {"date": "2026-12-03", "actual": 0, "pred": 50},   # actual = 0 不计入 MAPE
            {"date": "2026-12-04", "actual": 50, "pred": 40},
        ]}]},
        headers=HEADERS,
    )
    assert resp.status_code == 200
    r = resp.json()["items"][0]
    assert r["skuId"] == 101
    assert r["sampleCount"] == 3
    # MAPE = (0.1 + 0.1 + 0.2) / 3 = 0.1333
    assert r["mape"] == 0.1333
    # Bias = (90-100 + 220-200 + 40-50) / (100+200+50) = 0 / 350 = 0
    assert r["bias"] == 0.0


def test_backtest_no_valid_samples() -> None:
    resp = client.post(
        "/algo/v1/replenishment/backtest",
        json={"items": [{"skuId": 101, "samples": [{"date": "2026-12-01", "actual": 0, "pred": 5}]}]},
        headers=HEADERS,
    )
    assert resp.status_code == 200
    r = resp.json()["items"][0]
    assert r["sampleCount"] == 0
    assert r["mape"] is None
    assert r["bias"] is None
