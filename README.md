# Smart-Replenishment · 连锁餐饮门店订货与库存智能补货系统

《软件系统综合设计》课程项目 ｜ 演示品牌 **青禾餐饮 · 智能补货**

面向 11–100 家门店、已有 POS 的区域连锁餐企：用 POS 销量、库存与在途数据，按「门店 × SKU × 日」生成**可解释的补货建议**，并打通 **建议 → 订货 → 例外审批 → 收货验收 → 库存（批次/效期/盘点/报损）→ 预警 → 指标看板/报表** 的闭环。

## 1. 技术架构（不变量）

```
Vue 3 + Vite + Element Plus (:5173，/api 代理)
        │  只调 /api/v1/**（唯一对外 API）
        ▼
Spring Boot 3.2.12 / Java 17 (:8080，唯一写库者，包 com.canting.module.f1..f6)
        │  RestClient + X-Algo-Token（1s/3s，F2 8s；重试 1 次；失败降级）
        ├──────────────▶ FastAPI 算法服务 (:8500，无数据库、无状态，FastAPIProject/app)
        └──────────────▶ MySQL 8.0 (:3306，库 canting，utf8mb4)
```

## 2. 成员与分工

| 模块 | 负责人 | 职责 | 表前缀 | REST 前缀 | FastAPI |
|---|---|---|---|---|---|
| F1 主数据与数据接入 | 罗彬 20243063 | 门店/SKU/单位换算/供应商/BOM/销售快照/日历；账号与 JWT | `md_`（13） | `/api/v1/auth`、`/api/v1/master` | — |
| F2 智能补货建议 | 孟远 20243067（PM） | 预测、安全库存、建议量、解释、参数、回测、定时生成 | `rp_`（5） | `/api/v1/replenishment` | `/algo/v1/replenishment/{suggest,backtest}` |
| F3 订货单与例外审批 | 宋懿达 20243074 | 订货单、调量、额度/偏离率校验、审批任务与规则 | `od_`（7） | `/api/v1/orders` | — |
| F4 收货验收与库存 | 罗肖辉 20243064 | 收货验收、批次效期、库存流水、FEFO 领用、盘点、报损 | `iv_`（9） | `/api/v1/inventory` | `/algo/v1/inventory/fefo-allocate` |
| F5 预警中心 | 马晓俊毅 20243066 | 缺货/临期/超储/异常波动四类预警、处理与转派、规则 | `al_`（4） | `/api/v1/alerts` | `/algo/v1/alert/evaluate` |
| F6 指标看板与报表 | 麻敬杭 20243065 | 6 个指标看板、趋势下钻、目标、周报/月报导出 | `mt_`（4） | `/api/v1/dashboard` | — |

> 上游只读下游：F2 读 F1/F3/F4，F3 读 F1/F2，F4 读 F1/F3，F5 读 F1/F3/F4，F6 读 F1–F5。**跨模块只用 `com.canting.common.api` 门面接口，不 JOIN、不直连对方表。**

## 3. 目录结构

```
Smart-Replenishment/
├─ AGENTS.md                 给 AI 助手的自动加载摘要（红线 + 模块目录 + 流程）
├─ docs/CODING_GUIDE.md      ★ 编码规范与 AI 协作指南（唯一权威，每次编码前先读）
├─ backend/SmartReplenishmentBackend/     Spring Boot（Maven Wrapper：mvnw / mvnw.cmd）
├─ FastAPIProject/                        FastAPI 算法服务（app/main.py、app/routers、app/core、tests）
├─ front/SmartReplenishmentFront/         Vue 3 + Vite + TS（src/views/<模块>、src/api、src/router/modules）
├─ sql/                                   f1…f6 的 schema + seed（MySQL 8）
└─ scripts/db/init.sh                     按 F1→F6 建库灌种子（可重复执行）
```

## 4. 本地启动（Windows 建议 Git Bash；需要 JDK 17、Node ≥ 22.22 或 24 LTS、Python 3.12、MySQL 8.0）

```bash
# 0) 首次：建库并灌种子（会创建 canting 库，按 f1→f6 执行；可重复跑）
bash scripts/db/init.sh

# 1) 算法服务 :8500
cd FastAPIProject
python -m venv .venv && . .venv/Scripts/activate      # Git Bash；PowerShell 用 .venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --port 8500 --reload             # http://localhost:8500/docs ，健康检查 /algo/health

# 2) 后端 :8080（另开终端）
cd backend/SmartReplenishmentBackend
./mvnw spring-boot:run                                # Windows CMD：mvnw.cmd spring-boot:run
#   接口文档 http://localhost:8080/swagger-ui.html

# 3) 前端 :5173（另开终端）
cd front/SmartReplenishmentFront
npm install && npm run dev                            # http://localhost:5173
```

环境变量（都有本机默认值，可在 `application.yml` 用同名环境变量覆盖）：`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`、`ALGO_BASE_URL`、`ALGO_TOKEN`。

## 5. 种子账号（密码统一 `123456`）

| userId | username | 角色 | 姓名 | 门店范围 |
|---|---|---|---|---|
| 1 | `admin` | ADMIN 管理员 | 系统管理员 | 全部 |
| 3 | `planner` | PLANNER 总部计划员 | 李敏 | 全部 |
| 4 | `buyer` | BUYER 采购员 | 王强 | 全部（只读） |
| 8 | `supervisor` | SUPERVISOR 区域督导 | 周督导 | 区域 R01 = 门店 1、2 |
| 12 | `manager` | MANAGER 店长 | 张伟 | 门店 1（上海静安店） |
| 21 | `chef` | CHEF 厨师长 | 陈师傅 | 门店 1 |
| 22 | `clerk` | CLERK 库管/收货员 | 刘库管 | 门店 1 |
| 31 | `finance` | FINANCE 财务 | 赵会计 | 全部（只读） |

## 6. 编码规范（开工前必读）

1. **先读** [`docs/CODING_GUIDE.md`](docs/CODING_GUIDE.md) 的 §0.0「每次编码前 60 秒」+ §0.4「最小必读集」；AI 工具会自动读根目录 [`AGENTS.md`](AGENTS.md)。
2. **只改自己的模块**：`module/fX/**`、`sql/fX_*.sql`、`views/<模块>/**`、`api/<模块>.ts`、`types/<模块>.ts`、`router/modules/<模块>.ts`（算法同理只改自己的 `app/routers/fX_*.py`、`core/schemas_fX.py`、`tests/test_fX_*.py`）。`common/**`、`pom.xml`、`application.yml`、`package.json`、`vite.config.ts`、`main.ts`、`api/request.ts`、`router/index.ts`、`app/main.py`、`security.py`、`requirements.txt`、`docs/**`、`README.md`、`AGENTS.md` 由 PM 维护。
3. **红线**：Vue 只调 Spring Boot；FastAPI 不连库；跨模块只走门面；不新造表/字段/枚举/接口/依赖；统一 Result 信封与错误码；不提交 `.env`/`node_modules`/`target`/`.idea`/`__pycache__`。
4. **分支与提交**：`main` 保持可编译可启动；每人 `feat/fX-<模块>` 分支开发 → 自测通过 → PR（填 `.github/pull_request_template.md`）→ PM/另一位成员看 diff 后合并。提交信息 `type(scope): 中文简述`（如 `feat(F2): 每日建议生成`、`sql(F4): 批次与流水建表`）。
5. **DoD**：见 CODING_GUIDE §13.4；最小验证：后端 `./mvnw -q -DskipTests compile`（或 `./mvnw test`）、FastAPI `python -m pytest -q`、前端 `npm run type-check && npm run build`。

## 7. 文档

- [`docs/CODING_GUIDE.md`](docs/CODING_GUIDE.md) —— 项目口径、角色权限、功能地图、业务流程、算法与指标口径、目录与命名、数据库、接口契约（错误码/门面/REST/FastAPI）、编码规范、前端规范、AI 协作、Git 规范、冲突裁决、Day 0 记录、术语表。
- [`AGENTS.md`](AGENTS.md) —— 给 AI 的精简版（自动加载）。
- 阶段设计文档（用例图、类图、时序图、DDL 设计稿）在课程《过程》目录，不入库；契约结论已摘录进 `docs/CODING_GUIDE.md`。
