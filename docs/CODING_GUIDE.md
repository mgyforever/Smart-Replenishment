# Smart-Replenishment 编码规范与 AI 协作指南

> 《软件系统综合设计》· 项目《连锁餐饮门店订货与库存智能补货系统》· 编码阶段唯一口径文档
> 版本 **v1.5（编码基线 v2.1 · 入仓版 · Day 0 已执行 2026-12-30 · F1 最小集 + F2 全模块已落地 2026-12-31）** ｜ 编码开始 2026-12-31 ｜ 维护人：孟远（PM，20243067）
> 位置：本仓库 `docs/CODING_GUIDE.md`（唯一权威）｜ 根目录 `AGENTS.md` 是给 AI 的自动加载摘要（≤1 页，指向本文）
> 适用范围：本仓库（Smart-Replenishment）根目录、6 名成员本人及其 AI 助手。**每次编码前先过一遍 §0.0 的 60 秒清单**。
> 来源：阶段一调研、阶段二报告、阶段三各成员设计稿（在课程过程目录，不入库；结论已摘录入本文，无需再找原稿）。

---

## 目录

- [0. 先读：这份文档怎么用（含每次编码前 60 秒清单）](#0-先读这份文档怎么用)
- [1. 项目定位（口径冻结，不得改写）](#1-项目定位口径冻结不得改写)
- [2. 用户角色、权限与数据范围](#2-用户角色权限与数据范围)
- [3. 系统功能地图（F1–F6）](#3-系统功能地图f1f6)
- [4. 端到端业务流程与业务口径](#4-端到端业务流程与业务口径)
- [5. 架构、技术栈与端口（技术基线 v2.1）](#5-架构技术栈与端口技术基线-v21)
- [6. 仓库目录与文件落位（精确到类型）](#6-仓库目录与文件落位精确到类型)
- [7. 命名规范](#7-命名规范)
- [8. 数据库统一规范与表清单](#8-数据库统一规范与表清单)
- [9. 接口契约（冻结，不得擅改）](#9-接口契约冻结不得擅改)
- [10. 编码规范（Java / Python / Vue / SQL）](#10-编码规范java--python--vue--sql)
- [11. 前端统一规范（UI 与工程）](#11-前端统一规范ui-与工程)
- [12. AI 协作规范（给每位成员的 AI）](#12-ai-协作规范给每位成员的-ai)
- [13. 协作流程：分支、提交、验收](#13-协作流程分支提交验收)
- [14. 常见冲突与裁决口径](#14-常见冲突与裁决口径)
- [附录 A：Day 0 基线对齐清单（执行记录）](#附录-aday-0-基线对齐清单)
- [附录 B：与阶段三稿（v2.0）的差异及报告修订点](#附录-b与阶段三稿v20的差异及报告修订点)
- [附录 C：术语表](#附录-c术语表)

---

## 0. 先读：这份文档怎么用

### 0.0 每次编码前 60 秒（人和 AI 都照做）

1. `git pull --rebase origin main`（在 `feat/fX-*` 分支上先 rebase 到最新 main）；看一眼文末「修订记录」有没有新版本。
2. 找到 §3.1 总览表里你那一列：模块 → 表前缀 → REST 前缀 → 门面 → 负责人。
3. 记住边界：只改自己的 `module/fX/**`、`sql/fX_*.sql`、`views/<模块>/**`、`api/<模块>.ts`、`types/<模块>.ts`、`router/modules/<模块>.ts`；
   不动 `common/**`、`pom.xml`、`application.yml`、`package.json`、`vite.config.ts`、`main.ts`、`api/request.ts`、`router/index.ts`、`main.py`、`security.py`、`requirements.txt`、`docs/`、`README.md`；
   不新造表/字段/枚举/接口/依赖；跨模块只走门面。
4. 把 §0.2 的开场提示词 + 本轮任务 + 相关文件路径发给 AI，**等它先给「改动文件清单」**再让它写。
5. 改完按 §12.4 跑最小验证，按 §13.2 提交（提交说明里写"怎么测的"）。

### 0.1 规则优先级（冲突时按此裁决）

1. **本指南**（模块归属、目录、命名、接口、错误码、权限、数据库约束）；
2. 阶段三设计稿中**已冻结的契约**（表 4.1-4 门面接口、表 4.1-5 FastAPI 算法接口、各模块 `sql/fX_schema.sql` 与 Pydantic 模型）；
3. 阶段二报告（用例、角色、指标口径）；
4. AI 的通用经验 / 网上教程 —— **最低**，与本指南冲突时一律作废。

发现本指南自身矛盾或确实不合理：**停下来**，在群里写清"哪一条 → 冲突在哪 → 建议怎么改"，由 PM 裁决并改本文件（版本号 +0.1），**不要各自按自己的理解先写**。

### 0.2 给 AI 的开场提示词

- §0.2 下面是**通用模板**（给 PM / 写文档的人参考）。
- **成员直接用 §0.2.1 里属于自己的那一整段**（F1…F6 六段已按人填好路径），粘给 AI 后**只改「本轮任务」那一句**（任务变了就换一句；其他行不要动）。

**通用模板：**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：<F2 智能补货建议 / 孟远 / 20243067>
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f2/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f2/**
  数据库 sql/f2_schema.sql、sql/f2_seed.sql
  算法  FastAPIProject/app/core/schemas_f2.py、FastAPIProject/app/routers/f2_replenishment.py、FastAPIProject/tests/test_f2_replenishment.py
  前端  front/SmartReplenishmentFront/src/ 下的 views/replenishment/**、api/replenishment.ts、types/replenishment.ts、router/modules/replenishment.ts、components/replenishment/**、stores/replenishment.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

#### 0.2.1 六人专属提示词（整段复制，只改「本轮任务」那一句）

> 每段已把你名字和可改目录填好。**只用改 `- 本轮任务：<…>` 这一行**；没轮到你做的事，改完后别留下尖括号。

**F1 罗彬 · 主数据与数据接入**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：F1 主数据与数据接入 / 罗彬 / 20243063
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f1/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f1/**
  数据库 sql/f1_schema.sql、sql/f1_seed.sql
  前端  front/SmartReplenishmentFront/src/ 下的 views/master/**、views/login/**、api/master.ts、api/auth.ts、types/master.ts、types/auth.ts、router/modules/master.ts、components/master/**、stores/auth.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

**F2 孟远 · 智能补货建议**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：F2 智能补货建议 / 孟远 / 20243067
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f2/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f2/**
  数据库 sql/f2_schema.sql、sql/f2_seed.sql
  算法  FastAPIProject/app/core/schemas_f2.py、app/routers/f2_replenishment.py、tests/test_f2_replenishment.py
  前端  front/SmartReplenishmentFront/src/ 下的 views/replenishment/**、api/replenishment.ts、types/replenishment.ts、router/modules/replenishment.ts、components/replenishment/**、stores/replenishment.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

**F3 宋懿达 · 订货单与例外审批**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：F3 订货单与例外审批 / 宋懿达 / 20243074
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f3/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f3/**
  数据库 sql/f3_schema.sql、sql/f3_seed.sql
  前端  front/SmartReplenishmentFront/src/ 下的 views/orders/**、api/orders.ts、types/orders.ts、router/modules/orders.ts、components/orders/**、stores/orders.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

**F4 罗肖辉 · 收货验收与库存**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：F4 收货验收与库存 / 罗肖辉 / 20243064
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f4/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f4/**
  数据库 sql/f4_schema.sql、sql/f4_seed.sql
  算法  FastAPIProject/app/core/schemas_f4.py、app/routers/f4_fefo.py、tests/test_f4_fefo.py
  前端  front/SmartReplenishmentFront/src/ 下的 views/inventory/**、api/inventory.ts、types/inventory.ts、router/modules/inventory.ts、components/inventory/**、stores/inventory.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

**F5 马晓俊毅 · 预警中心**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：F5 预警中心 / 马晓俊毅 / 20243066
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f5/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f5/**
  数据库 sql/f5_schema.sql、sql/f5_seed.sql
  算法  FastAPIProject/app/core/schemas_f5.py、app/routers/f5_alert.py、tests/test_f5_alert.py
  前端  front/SmartReplenishmentFront/src/ 下的 views/alerts/**、api/alerts.ts、types/alerts.ts、router/modules/alerts.ts、components/alerts/**、stores/alerts.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

**F6 麻敬杭 · 指标看板与报表**

```text
你是《连锁餐饮门店订货与库存智能补货系统》（Smart-Replenishment）项目的 AI 编程助手。
先完整阅读仓库根目录的 AGENTS.md 与 docs/CODING_GUIDE.md（版本以文首为准），严格按它工作。

- 我是：F6 指标看板与报表 / 麻敬杭 / 20243065
- 本轮任务：<帮我把属于我的工作部分做完>
- 我只能新增/修改以下位置（其余一律不动，除非我明确点名）：
  后端  backend/SmartReplenishmentBackend/src/main/java/com/canting/module/f6/**
  测试  backend/SmartReplenishmentBackend/src/test/java/com/canting/module/f6/**
  数据库 sql/f6_schema.sql、sql/f6_seed.sql
  前端  front/SmartReplenishmentFront/src/ 下的 views/dashboard/**、api/dashboard.ts、types/dashboard.ts、router/modules/dashboard.ts、components/dashboard/**、stores/dashboard.ts
- 我不得修改：其他 module/f*、common/**、pom.xml、application.yml、package.json、vite.config.ts、src/router/index.ts、src/main.ts、src/api/request.ts、src/layouts/**、src/components/ 下的公共组件、src/assets/styles/**、别人的 sql / views / api / types（若确需修改，先停下来告诉我原因）
- 代码必须符合指南：包名、类名、表名、接口路径、JSON 字段（lowerCamelCase）、Result 信封、错误码、时间格式、命名、目录；
- 不得引入指南之外的新依赖、新表、新字段、新枚举、新角色、新接口；不得让 Vue 直连 FastAPI、不得让 FastAPI 连数据库、不得跨模块 JOIN 或注入对方 Mapper；
- 指南没写清楚的地方不要猜：列出 2~3 个候选做法和你的建议，等我确认；
- 每次回答先给「改动文件清单」，再给完整代码或 diff；不要给 TODO 占位实现或伪代码。
- 已定稿的类名/方法名/接口签名照抄，不要重命名。
```

> 说明：`stores/<模块>.ts` 用不上就不建；页面文件名按 §11.3 页面清单取（例：F2 `views/replenishment/SuggestionListView.vue`、F3 `orders/OrderListView.vue`）；只有 F2/F4/F5 有「算法」行。

### 0.3 红线（违反即打回，不管功能是否跑通）

1. Vue 不直连 FastAPI（8500）；FastAPI 不连 MySQL、不写业务表；MySQL 只有 Spring Boot 一个写库进程。
2. 不直连、不 JOIN、不 `@Autowired` 其他模块的表 / Mapper / Service；跨模块只用 `com.canting.common.api` 的门面接口。
3. 不修改别人前缀的表、不修改别人模块的 Java 包、文件、路由文件、SQL、页面（发现 bug 走门面/通知对方）。
4. 不新增指南未登记的表、字段、枚举值、角色、错误码、接口路径；不改已冻结的接口签名（只允许加新方法）。
5. 不把密钥、数据库密码、令牌写进代码仓库；不提交 `node_modules/`、`target/`、`.idea/`、`dist/`、`__pycache__/`、`.env`。
6. 不在 Spring Boot 里重新实现 F2/F4/F5 的算法（只允许写契约规定的"降级兜底"）；不在 FastAPI 里做鉴权以外的业务鉴权。
7. 不建用户表、不写登录接口（只有 F1 有 `md_user*` 与 `/api/v1/auth/**`）。
8. 保留 `// Generated by ...`、AI 署名、`TODO: 实现` 之类占位一律不算交付。

### 0.4 最小必读集（全文 1100+ 行，别一次把全文塞给 AI）

| 你是谁 | 每次编码前必读 |
|---|---|
| 所有成员 / 所有 AI | §0（用法+红线）· §3.1 总览 · §6（文件放哪里）· §7（命名）· §9（接口/错误码）· §12（AI 规范）· §13（Git/DoD） |
| 后端成员 | 另加 §4（流程与业务口径）· §8（数据库）· §10.1（Java） |
| F2 / F4 / F5（含算法） | 另加 §4.5、§4.7、§9.6、§10.2（Python） |
| 写前端页面 | 另加 §11（token / 布局 / 页面清单 / API 层约定） |
| 只做某模块页面或某接口 | 加读 §3.x 你那一节 + §11.3 你那几行 |

> AI 工具自动加载的是仓库根目录的 `AGENTS.md`（摘要）；本文件是完整版，AI 需要细节时按 § 号查阅。

---

## 1. 项目定位（口径冻结，不得改写）

| 项 | 统一口径 |
|---|---|
| 项目名称 | 连锁餐饮门店订货与库存智能补货系统（Smart-Replenishment） |
| 演示品牌 / 系统名 | 青禾餐饮 · 智能补货（前端用；logo 为墨绿底麦穗图标） |
| 一句话 | 面向 **11–100 家门店的区域连锁餐企**，用 POS 销量与库存/在途数据，按「门店×SKU×日」自动生成补货建议并解释，覆盖 **建议 → 订货 → 审批 → 收货 → 库存 → 预警 → 看板** 的闭环系统。 |
| 目标客户 | 11–100 家门店的区域连锁餐饮（中式正餐、火锅、快餐小吃为主）；直营为主、加盟为辅；**已有 POS**；目前靠 Excel + 微信群订货。 |
| 典型使用者 | 门店店长（每天看建议、改量、提交）、区域督导（截单前核异常、审批）、总部计划员（维护参数与规则、看全量）、库管/收货员（验收、盘点）、厨师长（领用/报量）、财务（看板与报表）、管理员。 |
| 解决的三件事 | ① 断货与积压靠"估"，在途不清 → 给可解释的**建议量 + 区间 + 计算过程**；② 多版表格+微信群审批易漏 → 系统内**额度/偏离率规则 + 审批任务**；③ 四个数量不留存，复盘分不清估错/少发/拒收 → **建议量、确认量、批准量、实收量分别留存**。 |
| 明确的边界（不做） | 不做收银/POS、不做财务记账与发票、不做供应商门户与配送调度/央厨排产、不做支付、不做线上商城；不做多级 BOM 成本核算（只到菜品-BOM 一级）。 |
| 设计原则 | ① 建议给到店长，**只处理例外**（正常品项可批量确认）；② 保留四个数量，按同一订单追踪差异；③ 先提示断货时点，再给建议量；④ 系统看不到的信息（宴席、天气）允许人工调量并选原因。 |

> 报告中所有关于背景、客户的表述以本节为准；阶段一调研文档是素材来源，不要再自行"扩写"客户群或市场规模。

---

## 2. 用户角色、权限与数据范围

### 2.1 角色代码（唯一一套，大写英文，存 `md_user.role`）

| 代码 | 角色 | 种子 userId | 说明 |
|---|---|---|---|
| `ADMIN` | 管理员 | 1 | 账号、权限、基础配置的超级角色（系统内测兜底） |
| `PLANNER` | 总部计划员 | 3 | 总部视角：维护补货参数、预警规则、审批规则；可发起重算；看全部门店 |
| `BUYER` | 采购员 | 4 | 只读：订货单、到货/库存、缺失预警；不做审批 |
| `SUPERVISOR` | 区域督导 | 8 | 区域内门店：核异常、**审批**例外订单、看板下钻 |
| `MANAGER` | 店长 | 12（张伟） | 本店：看建议、采纳/调量、创建与提交订货单、处理预警、看本店看板 |
| `CHEF` | 厨师长 | 21 | 本店：看建议、**领用出库**、看库存/预警 |
| `CLERK` | 库管 / 收货员 | 22 | 本店：**收货验收、批次登记、盘点、报损、领用执行**、库存台账 |
| `FINANCE` | 财务 / 成本会计 | 31 | 只读：看板、指标、报表导出（全部门店） |

> 角色代码一经写入 JWT `role` 与 `md_user.role`，全组只认这 8 个，不新增、不改名。**不建"加盟商""供应商"账号**（本期范围外）。

### 2.2 权限判定规则（代码必须实现这两步）

1. **功能权限（能不能做）**：按 `role` 判断，后端用 Spring Security 的 `hasRole / hasAuthority` 或 Service 内断言；
2. **数据范围（能看哪些店）**：`storeId` 必须 ∈ 当前用户的授权门店集合：
   - `ADMIN / PLANNER / FINANCE`（以及未配置门店范围的账号）→ 全部门店；
   - `SUPERVISOR` → 其 `md_user_region` 关联区域内门店（种子：R01 = 门店 1、2）；
   - `MANAGER / CHEF / CLERK` → 其 `md_user_store` 关联门店（种子：门店 1）。
   - 越权访问别家门店的参数或单据：**HTTP 403 + code 40300**，不得返回空列表蒙混。
3. 写操作还要校验"人/店/状态"：例如审批只有 `od_approval_task.assignee_user_id = 当前用户` 才能点（否则 403）；已处理的审批再点（409）。

### 2.3 功能权限矩阵（**编码新增冻结**；✅ 可写，◎ 只读，— 无权限）

| 功能 | ADMIN | PLANNER | BUYER | SUPERVISOR | MANAGER | CHEF | CLERK | FINANCE |
|---|---|---|---|---|---|---|---|---|
| 补货建议 查看 / 解释 | ✅ | ✅ | — | ✅ | ✅ | ✅ | — | — |
| 补货建议 采纳 / 调量 | ✅ | — | — | — | ✅ | — | — | — |
| 补货建议 手动重算 | ✅ | ✅ | — | ✅ | ✅ | — | — | — |
| 补货参数 查看 / 修改 | ✅ | ✅ | — | ◎ | ◎ | — | — | — |
| 订货单 创建/调整/提交 | ✅ | — | — | — | ✅ | — | — | — |
| 订货单 查看 | ✅ | ✅ | ✅ | ✅ | ✅ | — | ◎ | ◎ |
| 例外审批（待办/决定） | ✅ | ✅* | — | ✅ | — | — | — | — |
| 审批规则 / 额度 查看/修改 | ✅ | ✅ | — | ◎ | — | — | — | — |
| 收货验收 / 批次登记 / 盘点 / 报损 | ✅ | — | — | — | ◎ | — | ✅ | — |
| 领用出库 | ✅ | — | — | — | — | ✅ | ✅ | — |
| 库存台账 / 批次 查看 | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ◎ |
| 预警 查看 / 处理 / 转派 | ✅ | ✅ | ◎ | ✅ | ✅ | ✅ | ✅ | ◎ |
| 预警规则 查看 / 修改 | ✅ | ✅ | — | ◎ | — | — | — | — |
| 看板 / 指标 / 报表导出 | ✅ | ✅ | ◎ | ✅ | ✅（本店） | — | — | ✅ |
| 指标目标 查看 / 修改 | ✅ | ✅ | — | ◎ | — | — | — | ◎ |
| 主数据（门店/SKU/BOM/供应商/日历）维护 | ✅ | ✅ | — | — | — | — | — | — |
| POS 销售导入 / 异常修正 | ✅ | ✅ | — | — | — | — | — | — |
| 账号与权限管理 | ✅ | — | — | — | — | — | — | — |

\* `PLANNER` 只有在 `od_approval_rule.approver_role = 'PLANNER'` 或作为 `assignee_user_id` 时才有对应审批任务。

### 2.4 登录种子账号（F1 的 `sql/f1_seed.sql` 必须按此生成，密码统一 `123456`，BCrypt 存哈希）

| userId | username | 密码 | 角色 | 姓名 | 门店 / 区域 |
|---|---|---|---|---|---|
| 1 | `admin` | 123456 | ADMIN | 系统管理员 | 全部 |
| 3 | `planner` | 123456 | PLANNER | 李敏 | 全部 |
| 4 | `buyer` | 123456 | BUYER | 王强 | 全部 |
| 8 | `supervisor` | 123456 | SUPERVISOR | 周督导 | 区域 R01（门店 1、2） |
| 12 | `manager` | 123456 | MANAGER | 张伟 | 门店 1（上海静安店，默认店） |
| 21 | `chef` | 123456 | CHEF | 陈师傅 | 门店 1 |
| 22 | `clerk` | 123456 | CLERK | 刘库管 | 门店 1 |
| 31 | `finance` | 123456 | FINANCE | 赵会计 | 全部 |

门店：`1` 上海静安店（S001）、`2` 上海徐汇店（S002），区域 `R01`；SKU：`101` 西兰花、`102` 鸡腿肉、`103` 大米、`104` 生抽、`105` 鸡蛋、`106` 食用油（与 F2 原型一致）。

---

## 3. 系统功能地图（F1–F6）

### 3.1 总览表（分工 / 归属 / 契约，一表看全）

| | F1 主数据与数据接入 | F2 智能补货建议 | F3 订货单与例外审批 | F4 收货验收与库存 | F5 预警中心 | F6 指标看板与报表 |
|---|---|---|---|---|---|---|
| 负责人 | 罗彬 20243063 | **孟远 20243067（PM）** | 宋懿达 20243074 | 罗肖辉 20243064 | 马晓俊毅 20243066 | 麻敬杭 20243065 |
| 表前缀（张数） | `md_`（13） | `rp_`（5） | `od_`（7） | `iv_`（9） | `al_`（4） | `mt_`（4） |
| REST 前缀 | `/api/v1/auth/**`、`/api/v1/master/**` | `/api/v1/replenishment/**` | `/api/v1/orders/**` | `/api/v1/inventory/**` | `/api/v1/alerts/**` | `/api/v1/dashboard/**` |
| FastAPI 路由 | 无 | `/algo/v1/replenishment/{suggest,backtest}` | 无 | `/algo/v1/inventory/fefo-allocate` | `/algo/v1/alert/evaluate` | 无 |
| 读取的门面 | 无 | F1、F3、F4 | F1、F2 | F1、F3 | F1、F3、F4 | F1–F5 全部 |
| 提供的门面 | `MasterQueryApi` | `ReplenishmentQueryApi` | `OrderQueryApi` | `InventoryQueryApi` | `AlertQueryApi` | 无 |
| Java 控制层类 | `AuthController`、`MasterController` | `ReplenishmentController` | `OrderController` | `InventoryController` | `AlertController` | `DashboardController` |

> 口诀：**F1 是底座与账号；F2 算建议；F3 管单据与审批；F4 管货与账；F5 管异常；F6 只看数。** 上游只读下游、永不反向。

### 3.2 F1 主数据与数据接入（罗彬）

- **用例**：UC-11 维护门店资料、UC-12 维护商品与 BOM（«include» UC-12A 维护单位换算）、UC-13 维护供应商资料、UC-14 导入 POS 销售数据（«extend» UC-15 修正导入异常数据）、UC-16 维护促销与团餐日历。
- **职责**：门店、SKU、单位换算、供应商、菜品与 BOM、销售日快照、促销日历；**全组账号与权限底座**（`md_user*`、登录发 JWT、BCrypt、`CurrentUser`）。
- **表（13）**：`md_store`、`md_sku`（含 `std_cost`）、`md_unit_conversion`、`md_supplier`、`md_dish`、`md_dish_bom`、`md_sales_daily_snapshot`、`md_user`、`md_user_store`、`md_user_region`、`md_promo_calendar`、`md_import_exception`、`md_store_assortment`。
- **必须实现的门面**：`MasterQueryApi`（§9.4）。
- **关键口径**：SKU 成本一律取 `md_sku.std_cost`（DECIMAL(14,4)，元/基本单位）；每个 SKU 至少一条 `is_base=1` 的单位换算；BOM 损耗率 0–1；POS 导入按 `batch_no` 幂等，异常行进 `md_import_exception`（`OPEN/FIXED/DISCARDED`），整批失败回滚。
- **不做**：不写别的模块的业务表；不实现算法；不建 FastAPI 路由。

### 3.3 F2 智能补货建议（孟远）

- **用例**：UC-21 生成每日补货建议（定时器/计划员触发）、UC-22 查看补货建议与解释、UC-23 手动重算（«extend» UC-22）、UC-24 维护补货参数、UC-25 回测预测效果。
- **表（5）**：`rp_param`、`rp_forecast`、`rp_suggestion`、`rp_suggestion_item`、`rp_backtest`。
- **Java 类**（与设计类图一致）：`ReplenishmentController`、`SchedulerService`（@Scheduled 22:00）、`SuggestService`、`ForecastClient`（RestClient 封装 + 降级）、`ParamService`、`BacktestService`、5 个 Mapper、5 个实体、`ReplenishmentQueryApiImpl`。
- **FastAPI**：`/algo/v1/replenishment/suggest`、`/algo/v1/replenishment/backtest`（无状态、无数据库，X-Algo-Token）。
- **算法口径**：见 §4.5（预测 → SS → S → QD → Q → 区间 → 效期封顶）。
- **版本口径（以此为准）**：`rp_suggestion` 唯一键 `(store_id, sug_date, generate_mode, version_no)`；同日同模式可多版本，**同一时刻只有一条 `PUBLISHED`**（新版发布时旧版置 `SUPERSEDED`），读取只取 `PUBLISHED`；超时降级写 `algo_degraded=1` 并在 `constraint_note` 说明。
- **不做**：不写订单与库存；不写"创建订货单"；不改 F1/F3/F4 表。

### 3.4 F3 订货单与例外审批（宋懿达）

- **用例**：UC-31 创建订货单、UC-32 调整订货明细（«extend» UC-31）、UC-33 提交订货单（«include» UC-34 校验订货额度与阈值）、UC-35 发起例外审批（«extend» UC-33）、UC-36 审批例外订单、UC-37 查询订货单、UC-38 配置审批规则。
- **表（7）**：`od_order`、`od_order_line`、`od_order_adjust`、`od_approval_rule`、`od_approval_task`、`od_approval_record`、`od_store_quota`。
- **Java 类**：`OrderController`、`OrderService`、`ApprovalService`、`RuleService`、7 个 Mapper/实体、`OrderQueryApiImpl`。
- **四个数量**：`suggested_qty`（建议量，来自 F2）→ `order_qty`（确认量）→ `approved_qty`（批准量）→ `received_qty`（实收量，F4 回写）。订货金额 = `Σ(order_qty × sku.std_cost)`【假设口径】。
- **审批规则**：`od_approval_rule.threshold_type ∈ {AMOUNT, DEVIATION_RATE}`；**行偏离率 = |order_qty − suggested_qty| ÷ suggested_qty**（`suggested_qty=0` 时按 100% 计）；整单取**最大行偏离率**与该规则比较；金额 = 整单订货金额。命中任一 → `PENDING_APPROVAL` 并建 `od_approval_task`（按 `region_id` + `approver_role` 找审批人）；否则 → `SUBMITTED`。
- **幂等/并发**：`order_no` 唯一；`(task_id, action)` 唯一防重复审批；`od_order.order_version` 乐观锁（`UPDATE … WHERE order_version=?`）。
- **必须实现的门面**：`OrderQueryApi`（含 `applyReceiptResult(ReceiptResultCmd)`：按 `receiptNo` 幂等，重复返回上次结果，内容冲突 409）。

### 3.5 F4 收货验收与库存（罗肖辉）

- **用例**：UC-41 收货验收（«include» UC-42 登记批次与效期；«extend» UC-43 登记验收差异）、UC-44 领用出库、UC-45 库存盘点（«extend» UC-46 盘盈盘亏调整）、UC-47 登记报损、UC-48 查询库存台账。
- **表（9）**：`iv_receipt`、`iv_receipt_line`、`iv_batch_stock`、`iv_stock_ledger`、`iv_stock_count`、`iv_stock_count_line`、`iv_loss_report`、`iv_issue`、`iv_issue_line`。主键全部 `BIGINT AUTO_INCREMENT`（阶段二的 uuid 已作废），业务单号 `receipt_no / count_no / loss_no / issue_no` 唯一。
- **Java 类**：`InventoryController`、`ReceiptService`、`IssueService`、`CountService`、`LossService`、`StockQueryService`、`FefoClient`、9 个 Mapper/实体、`InventoryQueryApiImpl`。
- **FastAPI**：`POST /algo/v1/inventory/fefo-allocate`。
- **口径**：成本不落库，用 `MasterQueryApi.sku(skuId).stdCost` 现算；库存流水**只增不改**，撤销走冲正记录；扣减用条件更新 `WHERE on_hand_qty >= ?` 防负库存；F3 不可用时回写结果置 `f3_sync_status` 待同步，只重发结果不重复入库。
- **必须实现的门面**：`InventoryQueryApi`（availability 已扣预留/冻结；usage 每日用量；batches；lossCost）。

### 3.6 F5 预警中心（马晓俊毅）

- **用例**：UC-51 生成预警记录（整点巡检）、UC-52 查看预警列表、UC-53 处理预警、UC-54 转派预警（«extend» UC-53）、UC-55 配置预警规则。
- **表（4）**：`al_alert_rule`、`al_alert`、`al_alert_handle`、`al_alert_notification`。
- **Java 类**：`AlertController`、`AlertService`、`AlertQueryService`、`RuleService`、`AlertScheduler`（@Scheduled 每小时整点）、`AlertEvalClient`、`NotificationSender`、`AlertQueryApiImpl`。
- **FastAPI**：`POST /algo/v1/alert/evaluate`。
- **类型**：`SHORTAGE` 缺货、`NEAR_EXPIRY` 临期、`OVERSTOCK` 超储、`ABNORMAL` 异常波动。
- **去重**：`al_alert.active_mark TINYINT GENERATED ALWAYS AS (CASE WHEN status='OPEN' THEN 1 ELSE NULL END) STORED` + 唯一索引 `uk_alert_active(store_id, sku_id, alert_type, active_mark)`；已存在 OPEN 只更新 `trigger_value`，不重发通知；**不触发不改已有 OPEN**；处理/忽略后下一轮条件仍满足则新建。
- **状态枚举（编码统一）**：`al_alert.status ∈ {OPEN, HANDLED, IGNORED}`；处理动作 `action ∈ {HANDLE, IGNORE, TRANSFER}`：HANDLE→HANDLED、IGNORE→IGNORED、TRANSFER→仍 OPEN 只换处理人；处理记录只追加。
- **必须实现的门面**：`AlertQueryApi.shortageFacts(storeId, date)`。

### 3.7 F6 指标看板与报表（麻敬杭）

- **用例**：UC-61 查看综合指标看板、UC-62 下钻查看明细（«extend» UC-61）、UC-63 导出周报与月报、UC-64 配置指标目标值。
- **表（4）**：`mt_metric_definition`、`mt_metric_target`、`mt_metric_daily_snapshot`、`mt_report_job`。
- **Java 类**：`DashboardController`、`MetricQueryService`、`AggregationService`、`ReportService`、`ReportWorker`（@Async/@Scheduled）、4 个 Mapper/实体。
- **不调 FastAPI、不直连任何别人的表**，全部经门面取数聚合；门面未就绪时用本地 fixture（字段名严格按 §9.4），并在提交说明里列"依赖的未完成门面"。
- **六指标口径**：见 §4.6；数据状态 `OK / NO_DATA / ZERO_DENOMINATOR / PARTIAL`。

---

## 4. 端到端业务流程与业务口径

### 4.1 一条主链路（所有模块按此顺序衔接）

```mermaid
flowchart LR
  A[F1 POS 导入<br/>md_sales_daily_snapshot] --> B[F2 22:00 生成建议<br/>rp_suggestion]
  B --> C[F3 店长确认/调量<br/>od_order DRAFT]
  C --> D{提交校验<br/>额度 od_store_quota<br/>偏离 od_approval_rule}
  D -- 常规 --> E[SUBMITTED]
  D -- 命中 --> F[PENDING_APPROVAL<br/>od_approval_task]
  F -- 督导/计划员 通过 --> G[APPROVED]
  F -- 驳回 --> H[REJECTED]
  E --> I[F4 收货验收<br/>iv_receipt + iv_batch_stock + iv_stock_ledger]
  G --> I
  I -- applyReceiptResult 回写 --> J[od_order_line.received_qty<br/>PARTIALLY_RECEIVED / RECEIVED]
  I --> K[F4 领用出库 FEFO / 盘点 / 报损]
  K --> L[F5 整点巡检<br/>al_alert]
  K --> M[F6 02:00 快照 + 看板/报表]
  L --> M
```

### 4.2 时间表（@Scheduled，时区统一 `Asia/Shanghai`）

| 任务 | 模块 | 类 | cron | 作用 |
|---|---|---|---|---|
| 每日补货建议 | F2 | `SchedulerService` | `0 0 22 * * *` | 读参数/销量/库存/在途 → 调算法 → 写预测、建议、明细；同店同日重跑 → 新 `version_no`，旧 `PUBLISHED`→`SUPERSEDED` |
| 预警巡检 | F5 | `AlertScheduler` | `0 0 * * * *` | 读规则 → 取数 → 调算法 → upsert `al_alert` → 新建通知 |
| 指标日快照 | F6 | `ReportWorker` / 聚合任务 | `0 0 2 * * *` | 汇总 6 个指标的分子分母 → `mt_metric_daily_snapshot` |
| 报表任务 | F6 | `ReportWorker` | `@Async`（不 cron） | 拉取 → RUNNING → 生成 XLSX → SUCCESS/FAILED |

### 4.3 数量与金额口径（全组统一表述）

| 名称 | 字段 | 归属 | 说明 |
|---|---|---|---|
| 建议量 | `suggest_qty` / 行 `suggested_qty` | F2 → F3 | F2 按箱规取整且 ≥ MOQ 后的数量；F3 的 `suggested_qty` 是**快照拷贝**，之后不随 F2 重算变化 |
| 确认量 | `order_qty` | F3 | 店长最终提交的数量（可调，需填原因） |
| 批准量 | `approved_qty` | F3 | 审批通过时写；无需审批的单据提交时 = 确认量 |
| 实收量 | `received_qty` | F4 → F3 | 验收合格实收；部分收货累计 |
| 订货金额 | `total_amount` | F3 | `Σ(order_qty × md_sku.std_cost)`（估算，字段保留 2 位） |

### 4.4 订货单状态机（F3 唯一口径）

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> SUBMITTED: 店长提交·校验通过且未命中规则
  DRAFT --> PENDING_APPROVAL: 店长提交·命中额度/偏离率规则
  DRAFT --> CANCELLED: 店长取消
  PENDING_APPROVAL --> APPROVED: 审批人通过（写 approved_qty）
  PENDING_APPROVAL --> REJECTED: 审批人驳回
  REJECTED --> DRAFT: 店长修改后重新起草（新版本）
  SUBMITTED --> PARTIALLY_RECEIVED: 首次部分收货（F4 回写）
  SUBMITTED --> RECEIVED: 一次性收齐
  APPROVED --> PARTIALLY_RECEIVED: 首次部分收货
  APPROVED --> RECEIVED: 一次性收齐
  PARTIALLY_RECEIVED --> RECEIVED: 收齐
  RECEIVED --> CLOSED: 对账/关闭
  SUBMITTED --> CANCELLED: 截单前取消
  APPROVED --> CANCELLED: 未发货前取消
```

枚举取值：`DRAFT, PENDING_APPROVAL, SUBMITTED, APPROVED, REJECTED, PARTIALLY_RECEIVED, RECEIVED, CLOSED, CANCELLED`（大写，存 VARCHAR + CHECK）。`REJECTED` 单允许店长改后重新提交（生成新的提交动作/记录，不覆盖审批记录）。

### 4.5 F2 补货算法口径（FastAPI 与 Java 降级都按这份写）

- 输入（每 SKU）：`history[{date,qty}]`（近 56 天，缺日补 0、剔负值、升序）、`events[{date,eventType,upliftFactor}]`、`param{leadTimeDays, serviceLevel, moq, cartonQty, avgWindowDays, safetyDays?}`、`availableQty`、`inTransitQty`、`batchInfo{earliestExpiryDate, earliestBatchQty}`。
- 预测：A/B/C 分层（A：指数平滑 + 星期因子 + 事件系数；B：近 4 周加权移动 0.4/0.3/0.2/0.1；C：近 4 周均值）；**有效周数 < 4 走冷启动**：`y = 同店型同品类日均 × 0.9`，区间 `0.7y ~ 1.3y`，置信度"低"。
- 安全库存：`SS = ⌈z · σ · √L⌉`，`σ` 取近 8 周残差标准差（至少 4 周）；`z = Φ⁻¹(serviceLevel)`：90% → 1.28，95% → 1.65，97.5% → 1.96，99% → 2.33。
- 目标库存：`S = ⌈y·L + SS⌉`；净需求：`QD = max(0, S − availableQty − inTransitQty)`。
- 建议量：`QD = 0 → Q = 0`；否则 `Q = ⌈QD / cartonQty⌉ × cartonQty`，再 `Q = max(Q, moq)`。
- 效期封顶：若最早到期批次在 `r` 天内用不完，`E = max(0, 最早到期批次可用量 − r × 日均用量)`，`Q ← max(0, Q − E)`，`constraintNote` 追加说明。
- 建议区间：用预测下限 `lo`、上限 `hi` 代替 `y`，同一 SS/可用/在途/取整/MOQ 规则复算 → `suggestMin / suggestMax`。
- 置信度：有效周数 ≥ 8 → 高；4–7 → 中；< 4（冷启动）→ 低。
- 回测：`MAPE = mean(|actual − pred| / actual)`（只统计 `actual > 0`）；`Bias = Σ(pred − actual) / Σactual`；按门店×SKU×日滚动留出 4 周。
- 降级（Java，`ForecastClient`）：近 4 周 WMA + `z=1.65`，`algoDegraded=true`，`constraintNote` 记"算法服务不可用，已降级"；超时读 8s、重试 1 次。
- **实现细则（v1.5 补记；FastAPI `routers/f2_replenishment.py` 与 Java 降级均按此实现）**：
  - 分层判定：有效周数 ≥ 8 且周均 ≥ 10 且最长连续 0 销量 < 7 天 → A（HW 指数平滑 + 星期因子）；否则周均 ≥ 2 → B（4 周 WMA）；否则 C（近 4 周均值）；有效周数 < 4 → 冷启动 `COLD_START`。
  - 事件系数：目标日 `date == sugDate` 的 `upliftFactor` 连乘，作用于 A 类预测（B/C 与冷启动不叠加）。
  - 预测区间：A/B/C 取 `[0.75y, 1.25y]`；冷启动取 `[0.7y, 1.3y]`。
  - σ：A 取「去星期因子后指数平滑（α=0.3）」一步残差样本标准差；B/C 取「前 28 天滚动一步预测」残差（≥ 7 个，否则 0）；冷启动取有效日销量样本标准差。
  - z 查表：85% 1.036、90% 1.282、95% 1.645、97.5% 1.96、99% 2.33，其余 `Φ⁻¹` 保留 3 位。
  - 效期封顶 E 用基础预测 y 作日均用量，同一 E 对 Q、suggestMin、suggestMax 统一扣减（不重新取整/MOQ）；`constraintNote` 记录。
  - 冷启动日均：Spring 传 `categoryDailyAvg`（同门店同品类近 28 天总销量 ÷ 28 ÷ 该品类在售 SKU 数），缺省时算法回退到自身非零日销量均值。
  - 回测：`mape`/`bias` 为比例（0.0852 = 8.52%），`rp_backtest.mape/bias` 为 `DECIMAL(8,4)`；Java 用 4 周 WMA 生成预测样本（训练窗口不足 28 天的 SKU 跳过）。

### 4.6 F6 六指标口径（不得自创）

| 指标（code 建议） | 公式 | 数据来源（门面） | 分母为 0 时 |
|---|---|---|---|
| 缺货率 `STOCKOUT_RATE` | 缺货条数 ÷ 应售条数 | `AlertQueryApi.shortageFacts`、`MasterQueryApi.assortment` | `ZERO_DENOMINATOR` |
| 报损率 `LOSS_RATE` | 报损金额 ÷ 原料成本 | `InventoryQueryApi.lossCost`（lossAmount / rawCostAmount） | `ZERO_DENOMINATOR` |
| 库存周转天数 `INV_TURNOVER_DAYS` | 日末库存成本 ÷ 当日销货成本（区间用累计值比） | `lossCost`（inventoryCostValue / cogs） | `ZERO_DENOMINATOR` |
| 建议采纳率 `ADOPT_RATE` | 未调整建议条数 ÷ 建议总条数 | `ReplenishmentQueryApi.suggestion` | `ZERO_DENOMINATOR` |
| 预测误差 `MAPE` | 见 §4.5 | `ReplenishmentQueryApi.adoptionFacts` / F2 预测 | `NO_DATA`（无 actual>0 样本） |
| 目标达成率 `TARGET_HIT_RATE` | 按方向比较实际与目标（越大越好/越小越好） | `mt_metric_target` + 快照 | `NO_DATA` |

数据状态：`OK`（正常）、`NO_DATA`（无数据/未到截止）、`ZERO_DENOMINATOR`（分母为 0）、`PARTIAL`（部分上游门面失败）。

### 4.7 其它业务口径

- **可用库存** = 现有 − 预留/冻结（`InventoryQueryApi.availability` 直接给结果，调用方不得自行再扣）。
- **在途** = 已提交未验收的订货量（`OrderQueryApi.inTransit(storeId, skuId)`；返回量 + 预计到货日）；只扣一次，F2 计算 QD 时扣，F6/预警只展示。
- **FEFO 五条规则**：① 可用量 > 0；② 未冻结；③ 未过期（`expiryDate > today`，当天到期视同不可用）；④ 按 `expiryDate` 升序 → `firstReceivedAt` 升序 → `batchId` 升序；⑤ 每批取 `min(可用量, 剩余需求)`，不足返回 `shortageQty`。写入前复核 + 条件更新防负库存。
- **预警不触发不改已有 OPEN**；`HANDLED/IGNORED` 后若下一轮仍满足条件 → 新建 OPEN（`active_mark` 只对 OPEN 生效）。
- **金额/成本**：成本一律 `std_cost`（元/基本单位，DECIMAL(14,4)）；金额 2 位小数；数量 3 位小数；比例 0–1 小数（如 0.9500）。

---

## 5. 架构、技术栈与端口（技术基线 v2.1）

### 5.1 架构（不变量）

```mermaid
flowchart LR
  V["Vue 3 + Vite + Element Plus<br/>:5173（/api 代理）"] -->|"/api/v1/**（唯一对外 API）"| S["Spring Boot 3.2.12 / Java 17<br/>:8080（唯一写库者，模块化单体 com.canting.module.f1..f6）"]
  S -->|RestClient，X-Algo-Token<br/>连接 1s / 读 3s（F2 8s），重试 1 次，失败降级| F["FastAPI 算法服务<br/>:8500（无数据库、无状态）"]
  S --> D[("MySQL 8.0<br/>:3306 / 库 canting")]
  V -. "禁止直连" .-> F
  F -. "禁止连库" .-> D
```

- Vue **只**调 Spring Boot；Spring Boot 是唯一对外 API、唯一写库者；FastAPI 只做算法（无数据库、无状态、只认 `X-Algo-Token`）。
- 6 个模块是同一个 Spring Boot 进程内的包（`com.canting.module.f1..f6`），**不拆微服务、不加注册中心/MQ/Redis**。

### 5.2 版本清单（**Day 0 按此锁定**；与阶段三稿 v2.0 的差异见附录 B）

| 层 | 组件 | 版本（锁定） | 备注 |
|---|---|---|---|
| 后端 | Java | 17 | `pom.xml` `<java.version>17</java.version>` |
| 后端 | Spring Boot | **3.2.12** | 父 POM；脚手架现为 4.2.1，Day 0 改回（附录 A） |
| 后端 | spring-boot-starter-web / validation / security / test | 由父 POM 管理 | 登录鉴权、校验、单测 |
| 后端 | MyBatis-Plus | **3.5.19** | `com.baomidou:mybatis-plus-spring-boot3-starter` + `mybatis-plus-jsqlparser`（3.5.9 起分页插件单独拆出，必须一起加） |
| 后端 | springdoc-openapi | **2.5.0** | `springdoc-openapi-starter-webmvc-ui`；`/swagger-ui.html` |
| 后端 | jjwt | **0.12.6** | `jjwt-api` + `jjwt-impl`(runtime) + `jjwt-jackson`(runtime) |
| 后端 | mysql-connector-j、lombok | 父 POM 管理 | lombok optional |
| 算法 | Python | 3.12 | venv 在 `FastAPIProject/.venv`（不入库） |
| 算法 | fastapi / uvicorn[standard] / pydantic / numpy | ≥0.115 / ≥0.30 / ≥2.7 / ≥1.26 | 写进 `FastAPIProject/requirements.txt`；pytest、httpx 放 dev 依赖 |
| 前端 | Node.js | **≥ 22.22.2 或 24 LTS（≥ 24.15）**【建议 24 LTS】 | 脚手架 `engines` 写的是 `^22.18.0` 或 `>=24.12.0`，但依赖（which@7、whatwg-url@17 等）实际要求 22.22.2+ / 24.15+；低于此版本 `npm install` 会刷 `EBADENGINE` 警告（构建通常仍能过，但别用 22.13 这种旧版） |
| 前端 | Vue / Vite / TypeScript | 3.5.x / 8.x / ~6.0 | 以脚手架实际为准（`npm ls` 锁版本） |
| 前端 | vue-router / Pinia | 5.x / 4.x | 脚手架已带 |
| 前端 | Element Plus / @element-plus/icons-vue / axios / echarts | 2.14.x / 2.3.x / 1.23.x / 6.1.x（Day 0 已装：2.14.10 / 2.3.2 / 1.23.0 / 6.1.0） | **Day 0 由 PM 一次装好**，其他人不再加依赖（图表统一 ECharts） |
| 数据库 | MySQL | 8.0（InnoDB、utf8mb4_0900_ai_ci） | 库名 `canting` |

> 禁止随手升级/降级任何依赖；需要新依赖 → 在群里报 PM → PM 装完并更新本表 + README。

### 5.3 端口、进程、启动命令

| 进程 | 端口 | 启动命令（在各自目录） | 说明 |
|---|---|---|---|
| 前端 Vite | 5173 | `cd front/SmartReplenishmentFront && npm install && npm run dev` | `vite.config.ts` 设 `server.port=5173`、proxy `/api → http://localhost:8080` |
| Spring Boot | 8080 | `cd backend/SmartReplenishmentBackend && ./mvnw spring-boot:run`（Windows CMD/PowerShell：`mvnw.cmd spring-boot:run`；也可用全局 `mvn`） | 仓库自带 Maven Wrapper，不必单独装 Maven；`application.yml` 显式写 `server.port: 8080` |
| FastAPI | 8500 | `cd FastAPIProject && python -m venv .venv`（首次）→ 激活 `.venv`（Windows：`.venv\Scripts\activate`）→ `pip install -r requirements.txt` → `uvicorn app.main:app --port 8500 --reload` | `/docs` 可在线试算法；venv 不入库 |
| MySQL | 3306 | 本机 MySQL 8.0 / Docker | 库 `canting`，种子密码 `123456` |
| 算法健康检查 | 8500 | `GET /algo/health` | 返回 `{"status":"ok","version":"1.0.0"}` |

> Windows 备注：`sql/` 初始化脚本是 bash，请在 **Git Bash**（或 WSL）里跑 `bash scripts/db/init.sh`；PowerShell 不能直接执行 `.sh`。行尾已由根目录 `.gitattributes` 固定（`*.sh` LF）。

### 5.4 环境变量与配置（`application.yml` 用占位符，默认值仅用于本机开发）

| 变量 | 示例/默认 | 用途 |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/canting?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true` | 数据源 |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `123456` | 数据源账号 |
| `JWT_SECRET` | `dev-only-secret-change-me-0123456789abcdef`（≥32 字节） | HS256 签名；过期 12h |
| `ALGO_BASE_URL` | `http://localhost:8500` | RestClient 基地址（**仅后端读**） |
| `ALGO_TOKEN` | `dev-algo-token` | 请求头 `X-Algo-Token`，两端一致 |
| `TZ` / Jackson | `Asia/Shanghai` | 业务时区；cron `zone="Asia/Shanghai"` |

`application.yml` 必需项（Day 0 由 F1 改好）：`server.port: 8080`、数据源、`spring.jackson.time-zone: Asia/Shanghai`、`mybatis-plus.configuration.map-underscore-to-camel-case: true`、`logging.level.com.canting: info`、`app.algo.base-url/token`、`app.jwt.secret/expire-hours`、`spring.servlet.multipart.max-file-size: 10MB`。

### 5.5 跨服务调用与降级（不得改写）

| 调用方 | 被调 | 连接/读超时 | 重试 | 降级（必须实现并有日志 WARN） |
|---|---|---|---|---|
| F2 `ForecastClient` | `/algo/v1/replenishment/suggest` | 1s / 8s | 1 次 | 近 4 周 WMA + `z=1.65`，`algoDegraded=true` |
| F2 `ForecastClient` | `/algo/v1/replenishment/backtest` | 1s / 3s | 1 次 | 本次回测标记 `FAILED`，不写假指标 |
| F4 `FefoClient` | `/algo/v1/inventory/fefo-allocate` | 1s / 3s | 1 次 | Java 按同一 FEFO 规则排序分配，日志 WARN |
| F5 `AlertEvalClient` | `/algo/v1/alert/evaluate` | 1s / 3s | 1 次 | 本轮跳过（不新建、不关闭任何预警），日志 WARN |
| 手动重算 UC-23 | 同上 | 1s / 8s | 1 次 | 不可降级时返回 503 + code 50300（旧版本保持不变） |

统一用 Spring 的 `RestClient`（`RestClientConfig` 里建 `algoRestClient` Bean，统一加 `X-Algo-Token` 头与超时）；禁止用 `HttpClient`/`RestTemplate` 另起一套。

---

## 6. 仓库目录与文件落位（精确到类型）

> 顶层目录以仓库现状为准（`backend/`、`FastAPIProject/`、`front/`）；阶段三报告 4.1.6 写的 `algo-service/`、`frontend/` 分别对应 `FastAPIProject/`、`front/SmartReplenishmentFront/`（附录 B 已列修订）。

### 6.1 总目录树（编码完成后应长这样）

```text
Smart-Replenishment/
├─ AGENTS.md                              ★ PM：给 AI 的自动加载摘要（红线 + 模块目录 + 流程，指向 docs/CODING_GUIDE.md）
├─ README.md                              启动步骤、账号、端口、环境变量（PM 维护）
├─ .gitattributes                         行尾规则：*.sh LF、*.cmd CRLF（避免 Windows 把 sh 存成 CRLF）
├─ .github/pull_request_template.md       合并前自查清单（DoD 勾选）
├─ docs/CODING_GUIDE.md                   ★ 本文件（唯一权威，改它要找 PM）
├─ .gitignore                             根级：.idea/、*.iml、.DS_Store、.env、*.log
├─ backend/
│  └─ SmartReplenishmentBackend/          Maven 工程（Java 17、Spring Boot 3.2.12，:8080）
│     ├─ pom.xml                          ★ 只有 F1/PM 可改
│     └─ src/
│        ├─ main/
│        │  ├─ java/com/canting/
│        │  │  ├─ CantingApplication.java           启动类（@SpringBootApplication @MapperScan）
│        │  │  ├─ common/                            ★ PM 收口，各模块不得改
│        │  │  │  ├─ web/          Result.java, PageResult.java, PageQuery.java
│        │  │  │  ├─ exception/    ErrorCode.java, BizException.java, GlobalExceptionHandler.java
│        │  │  │  ├─ security/     JwtAuthenticationFilter.java, CurrentUser.java, CurrentUserHolder.java, JwtService.java
│        │  │  │  ├─ config/       SecurityConfig.java, MybatisPlusConfig.java, OpenApiConfig.java, RestClientConfig.java（Day 0 已实现）
│        │  │  │  ├─ api/          MasterQueryApi, ReplenishmentQueryApi, OrderQueryApi, InventoryQueryApi, AlertQueryApi
│        │  │  │  ├─ dto/          StoreDto, SkuDto, SuggestionDto, SuggestionItemDto, OrderLineDto, AvailabilityDto, BatchDto, LossCostDto, ShortageFactDto, ReceiptResultCmd …
│        │  │  │  ├─ enums/        跨模块共享枚举（RoleCode、OrderStatus 等；只增）
│        │  │  │  └─ util/         DateRangeUtil 等纯工具
│        │  │  └─ module/
│        │  │     ├─ f1/  controller/ service/ mapper/ entity/ dto/ api/ config?(无)
│        │  │     ├─ f2/  controller/ service/ scheduler/ client/ mapper/ entity/ dto/ api/
│        │  │     ├─ f3/  controller/ service/ mapper/ entity/ dto/ api/
│        │  │     ├─ f4/  controller/ service/ client/ mapper/ entity/ dto/ api/
│        │  │     ├─ f5/  controller/ service/ scheduler/ client/ mapper/ entity/ dto/ api/
│        │  │     └─ f6/  controller/ service/ worker/ mapper/ entity/ dto/
│        │  └─ resources/
│        │     ├─ application.yml                     ★ 只有 F1/PM 可改
│        │     └─ mapper/                             MyBatis XML（按需）：mapper/f2/SuggestionMapper.xml
│        └─ test/java/com/canting/
│           ├─ CantingApplicationTests.java
│           └─ module/f2/service/SuggestServiceTest.java …（按被测类所在包镜像）
├─ FastAPIProject/                        FastAPI 算法服务（Python 3.12，:8500，无数据库）
│  ├─ requirements.txt                    ★ PM 维护
│  ├─ .gitignore                          __pycache__/、.venv/、.pytest_cache/、.idea/
│  ├─ app/
│  │  ├─ __init__.py
│  │  ├─ main.py                          ★ PM 维护：FastAPI(title="Smart-Replenishment Algo", version="1.0.0")、include_router、GET /algo/health
│  │  ├─ core/
│  │  │  ├─ __init__.py
│  │  │  ├─ security.py                   ★ PM：校验请求头 X-Algo-Token（Depends）
│  │  │  ├─ schemas_f2.py                 ← 孟远
│  │  │  ├─ schemas_f4.py                 ← 罗肖辉
│  │  │  └─ schemas_f5.py                 ← 马晓俊毅
│  │  └─ routers/
│  │     ├─ __init__.py
│  │     ├─ f2_replenishment.py           ← 孟远：POST /algo/v1/replenishment/suggest、/backtest
│  │     ├─ f4_fefo.py                    ← 罗肖辉：POST /algo/v1/inventory/fefo-allocate
│  │     └─ f5_alert.py                   ← 马晓俊毅：POST /algo/v1/alert/evaluate
│  ├─ pytest.ini                          pythonpath=. / testpaths=tests
│  └─ tests/
│     ├─ test_health.py                   ★ PM：/algo/health 冒烟
│     ├─ test_f2_replenishment.py         ← 孟远
│     ├─ test_f4_fefo.py                  ← 罗肖辉
│     └─ test_f5_alert.py                 ← 马晓俊毅
├─ front/
│  └─ SmartReplenishmentFront/            Vue 3 + Vite + TS（:5173）
│     ├─ package.json                     ★ 只有 PM 可改（依赖锁定后）
│     ├─ vite.config.ts                   ★ PM：server.port 5173、proxy /api → http://localhost:8080
│     ├─ index.html                       ★ PM（title：青禾餐饮 · 智能补货）
│     └─ src/
│        ├─ main.ts                       ★ 入口：tokens.css/main.css、ElementPlus(zh-cn)、pinia、router
│        ├─ App.vue                       ★ 只有 <RouterView/>（布局在 layouts/）
│        ├─ assets/
│        │  ├─ logo.svg                   ← PM（墨绿麦穗 logo）
│        │  └─ styles/{tokens.css, main.css}   ★ 设计变量（§11.1）+ 全局样式/Element Plus 变量映射
│        ├─ layouts/MainLayout.vue        ★ PM：侧栏(184px)+顶栏(54px)+<RouterView/>
│        ├─ components/
│        │  ├─ AppSidebar.vue / AppTopbar.vue      ★ PM
│        │  ├─ PageHeader.vue / StatCard.vue / StatusTag.vue / BaseChart.vue（公共组件，PM 维护）
│        │  └─ <模块专有组件>/Xxx.vue            各模块自建，如 components/replenishment/ExplainPanel.vue
│        ├─ router/
│        │  ├─ index.ts                   ★ PM：汇总 modules/*、路由守卫
│        │  └─ modules/                   master.ts / replenishment.ts / orders.ts / inventory.ts / alerts.ts / dashboard.ts（各模块只改自己的）
│        ├─ stores/
│        │  ├─ auth.ts                    ← F1：token、当前用户、角色、可访问门店
│        │  └─ app.ts                     ★ PM：当前门店 storeId、业务日期
│        ├─ api/
│        │  ├─ request.ts                 ★ PM：axios 实例（baseURL '/api/v1'、Bearer 注入、Result 拆包、401/403 处理）
│        │  ├─ auth.ts / master.ts / replenishment.ts / orders.ts / inventory.ts / alerts.ts / dashboard.ts（各模块只改自己的）
│        ├─ types/
│        │  ├─ common.ts                  ★ PM：Result、PageResult、PageQuery
│        │  └─ auth.ts / master.ts / …     各模块（与 api 同名）
│        ├─ utils/                        format.ts（数字/单位/日期）、download.ts（blob 下载）★ PM
│        ├─ composables/                  usePagination.ts、useConfirm.ts ★ PM
│        └─ views/
│           ├─ login/LoginView.vue                ← F1
│           ├─ placeholder/NotReadyView.vue       ★ PM：未登记路由的占位（"页面建设中"）
│           ├─ master/{StoreListView,SkuBomView,SupplierListView,CalendarView,PosImportView}.vue ← F1
│           ├─ replenishment/{SuggestionListView,ParamListView,BacktestView}.vue ← F2
│           ├─ orders/{OrderListView,OrderEditView,ApprovalTaskView,ApprovalRuleView}.vue ← F3
│           ├─ inventory/{ReceiptListView,ReceiptEditView,IssueListView,StockCountView,LossReportView,StockLedgerView}.vue ← F4
│           ├─ alerts/{AlertListView,AlertRuleView}.vue ← F5
│           └─ dashboard/{DashboardView,MetricTrendView,ReportCenterView}.vue ← F6
├─ sql/                                   MySQL 8 脚本（只能改自己前缀的两个文件）
│  ├─ f1_schema.sql / f1_seed.sql         ← 罗彬
│  ├─ f2_schema.sql / f2_seed.sql         ← 孟远
│  ├─ f3_schema.sql / f3_seed.sql         ← 宋懿达
│  ├─ f4_schema.sql / f4_seed.sql         ← 罗肖辉
│  ├─ f5_schema.sql / f5_seed.sql         ← 马晓俊毅
│  └─ f6_schema.sql / f6_seed.sql         ← 麻敬杭
└─ scripts/
   └─ db/init.sh                          ★ PM：按 f1→f6 顺序执行 schema 再 seed（可重复执行）
```

### 6.2 「什么类型的文件放哪里」速查表（AI 必查）

| 文件类型 | 必须放的位置 | 命名示例 |
|---|---|---|
| Spring Boot 启动类 | `src/main/java/com/canting/CantingApplication.java` | 全组唯一 |
| Controller（边界类） | `module/fX/controller/` | `ReplenishmentController.java` |
| Service（控制类，业务编排） | `module/fX/service/` | `SuggestService.java`、`OrderService.java` |
| @Scheduled 任务入口 | `module/fX/scheduler/` | `SchedulerService.java`、`AlertScheduler.java` |
| @Async 报表执行器 | `module/f6/worker/` | `ReportWorker.java` |
| RestClient 客户端（调 FastAPI） | `module/fX/client/` | `ForecastClient.java`、`FefoClient.java`、`AlertEvalClient.java` |
| Mapper 接口（DAO） | `module/fX/mapper/` | `ReplenishmentSuggestionMapper.java` |
| 实体（表映射，@TableName） | `module/fX/entity/` | `ReplenishmentSuggestion.java` |
| 模块私有 DTO（REST 入参/出参） | `module/fX/dto/` | `RecalculateRequest.java`、`SuggestionResponse.java`、`ParamView.java` |
| 门面接口 | `common/api/` | `OrderQueryApi.java`（只读查询类，后缀 `QueryApi`） |
| 门面接口实现 | `module/fX/api/` | `OrderQueryApiImpl.java`（`@Service`，只读本模块） |
| 门面 DTO / 写命令 | `common/dto/` | `SkuDto.java`、`SuggestionDto.java`、`ReceiptResultCmd.java` |
| 统一响应 / 分页 / 错误码 / 异常处理 | `common/web/`、`common/exception/` | `Result.java`、`PageResult.java`、`ErrorCode.java`、`BizException.java`、`GlobalExceptionHandler.java` |
| 安全（JWT 过滤器、当前用户） | `common/security/` + F1 的 `service/AuthService.java` | `JwtAuthenticationFilter.java`、`CurrentUser.java` |
| Spring 配置（Security/MP/Jackson/OpenAPI/RestClient/Web） | `common/config/` | `SecurityConfig.java`、`RestClientConfig.java` |
| 跨模块共享枚举 | `common/enums/` | `RoleCode.java`、`OrderStatus.java` |
| 静态资源 / 配置 | `src/main/resources/application.yml` | ★ 只有 F1/PM 改；其余人用 `@ConfigurationProperties` 只读 |
| MyBatis XML（复杂 SQL 才用） | `src/main/resources/mapper/fX/` | `ApprovalTaskMapper.xml` |
| Java 单测 | `src/test/java/com/canting/module/fX/...`（镜像被测试包） | `SuggestServiceTest.java`、`OrderServiceTest.java` |
| FastAPI 路由 | `FastAPIProject/app/routers/` | `f2_replenishment.py` |
| FastAPI Pydantic 模型 | `FastAPIProject/app/core/` | `schemas_f2.py` |
| FastAPI 公共/鉴权 | `FastAPIProject/app/main.py`、`app/core/security.py` | ★ 只有 PM 改 |
| FastAPI 测试 | `FastAPIProject/tests/` | `test_f2_replenishment.py` |
| Python 依赖 | `FastAPIProject/requirements.txt` | ★ 只有 PM 改 |
| Vue 页面（路由级） | `front/SmartReplenishmentFront/src/views/<模块>/` | `SuggestionListView.vue` |
| Vue 可复用组件 | `src/components/<模块>/`（公共的放 `src/components/`） | `ExplainPanel.vue` |
| 前端 API 请求 | `src/api/` | `replenishment.ts`（每个后端 domain 一个文件） |
| 前端 TS 类型 | `src/types/` | `replenishment.ts` |
| 路由模块 | `src/router/modules/` | `replenishment.ts` |
| Pinia store | `src/stores/` | `auth.ts`、`app.ts`、`replenishment.ts` |
| 全局工具 / 组合式函数 | `src/utils/`、`src/composables/` | `format.ts`、`usePagination.ts` |
| SQL 脚本 | `sql/` | `f2_schema.sql`、`f2_seed.sql` |
| 脚本 | `scripts/db/` | `init.sh` |
| 设计/流程文档（可选） | `docs/`（需 PM 同意才新建） | `docs/api-notes.md` |

### 6.3 模块内包结构（照抄）

```text
com.canting.module.f2
├─ controller/ReplenishmentController.java
├─ service/{SuggestService,ParamService,BacktestService}.java
├─ scheduler/SchedulerService.java
├─ client/ForecastClient.java
├─ mapper/{ReplenishmentParamMapper,DemandForecastMapper,ReplenishmentSuggestionMapper,SuggestionItemMapper,BacktestRecordMapper}.java
├─ entity/{ReplenishmentParam,DemandForecast,ReplenishmentSuggestion,SuggestionItem,BacktestRecord}.java
├─ dto/{RecalculateRequest,ParamUpdateRequest,SuggestionResponse,ParamResponse,BacktestRequest,BacktestResponse}.java
└─ api/ReplenishmentQueryApiImpl.java
```

> 其余模块同理：`f1`（无 scheduler/client；多 `AuthService`、`ImportService`）、`f3`（无 scheduler/client）、`f4`（有 `client/FefoClient`）、`f5`（有 `scheduler/AlertScheduler`、`client/AlertEvalClient`）、`f6`（有 `worker/ReportWorker`）。

---

## 7. 命名规范

### 7.1 通用

- 目录：全小写；Java 包用小写单数（`module.f1`）；Vue 目录用小写（`views/replenishment`、`components/replenishment`）。
- 文件编码 UTF-8（无 BOM），换行 LF，文件末尾留空行。
- 缩进：Java/Python 4 空格；Vue/TS/CSS/JSON/YAML 2 空格。
- 行宽：Java ≤ 120，Python ≤ 100，TS ≤ 120；不允许一行多语句。
- 术语统一：`SKU` 统一大写；代码里 `sku`（小写）用于字段/变量；"箱规" = `cartonQty`；"最小起订量" = `moq`；"提前期" = `leadTimeDays`；"安全库存" = `safetyStock`；"在途" = `inTransitQty`；"可用库存" = `availableQty`。

### 7.2 Java 命名

| 对象 | 规则 | 例 |
|---|---|---|
| 包 | 全小写，`com.canting.<层>.<模块>.<子层>` | `com.canting.module.f2.service` |
| 类/接口 | 大驼峰（UpperCamelCase） | `ReplenishmentController`、`MasterQueryApi` |
| 门面接口 | `<域>QueryApi`；写命令用 `<动作>Cmd` | `InventoryQueryApi`、`ReceiptResultCmd` |
| Controller | `<域>Controller` | `OrderController`、`AlertController`、`DashboardController` |
| Service | `<域>Service` / `<动作>Service`（不用 I 前缀、不搞 Impl 接口） | `SuggestService`、`OrderService` |
| Mapper | `<实体>Mapper extends BaseMapper<实体>` | `SuggestionItemMapper` |
| 实体 | 大驼峰、单数、不加前缀（见 §8.3 表） | `ReplenishmentSuggestion` |
| REST 入参 | `XxxRequest` | `CreateOrderRequest`、`RecalculateRequest` |
| REST 出参 | `XxxResponse` / `XxxView`（列表项可用 View） | `OrderDetailResponse`、`SuggestionView` |
| 方法 | 小驼峰，动词开头 | `generateDaily`、`recalculate`、`applyReceipt` |
| 布尔 | `isXxx` / `hasXxx` / `enabled` | `isBase`、`isShortage`、`enabled` |
| 常量 | `UPPER_SNAKE_CASE` | `DEFAULT_SERVICE_LEVEL`、`ALGO_DEGRADED_NOTE` |
| 枚举 | 枚举类名 `XxxStatus`/`XxxType`，值 `UPPER_SNAKE_CASE` | `OrderStatus.PENDING_APPROVAL` |
| 泛型 | 单字母 `T`、`K`、`V`、`E` | `Result<T>` |
| URL / JSON | URL 段 kebab-case 复数资源；JSON 字段 lowerCamelCase | `/api/v1/orders/approval-rules`；`suggestQty` |

### 7.3 数据库 / Python / Vue

| 对象 | 规则 | 例 |
|---|---|---|
| 表名 | 小写 snake_case，`<前缀>_<名词单数>` | `rp_suggestion_item`、`od_approval_rule` |
| 列名 | 小写 snake_case；主键 `<表名缩写>_id`；时间 `_at`，日期 `_date` | `sug_date`、`created_at`、`effective_date` |
| 索引 | `uk_<语义>` 唯一、`idx_<语义>` 普通、`fk_<表>_<目标>` 外键 | `uk_suggestion_ver`、`idx_param_lookup` |
| CHECK | `ck_<表缩写>_<字段/含义>` | `ck_param_sl` |
| Python 模块 | 小写 snake_case；路由文件 `f<模块>_<主题>.py` | `f2_replenishment.py`、`f4_fefo.py`、`f5_alert.py` |
| Python 类/模型 | 大驼峰；Pydantic 请求 `XxxRequest`、响应 `XxxResponse`；内部 `XxxIn`/`XxxOut` | `SuggestRequest`、`SuggestResponse`、`SkuInput` |
| Python 函数 | 小写 snake_case，纯函数可加下划线私有 | `compute_safety_stock`、`_round_to_carton` |
| Python 常量 | `UPPER_SNAKE_CASE` | `Z_TABLE` |
| Vue 组件文件 | 大驼峰（多单词） | `SuggestionListView.vue`、`ExplainPanel.vue` |
| 视图文件 | `<域><页面>View.vue` | `OrderEditView.vue`、`AlertListView.vue` |
| 组合式函数 | `useXxx`，文件 `useXxx.ts` | `usePagination.ts` |
| store | `useXxxStore`，文件 `xxx.ts` | `useAuthStore`（`stores/auth.ts`） |
| 路由 name | 小写 kebab-case，与路径一致 | `replenishment-suggestions` |
| CSS 变量 | 设计 token `--c-*` / `--r-*` / `--font-*` | `--c-pri`、`--c-side` |
| 资源文件 | 小写 kebab-case | `logo.svg`、`empty-state.svg` |

### 7.4 业务单号格式（**编码新增统一**，F1 导入批次也照此）

`<TYPE>-<yyyyMMdd>-<门店号 2 位>-<4 位流水>`，例：`PO-20261229-01-0007`。TYPE：订货单 `PO`、验收单 `RC`、领用单 `IS`、盘点单 `SC`、报损单 `LS`、POS 导入批次 `POS`（无门店时用 `00`）。单号由后端生成，前端只展示；`*_no` 列唯一。

---

## 8. 数据库统一规范与表清单

### 8.1 连接与通用规则

- MySQL 8.0，库 **`canting`**，字符集 `utf8mb4`，排序 `utf8mb4_0900_ai_ci`，引擎 `InnoDB`。
- 表名/列名全小写 snake_case；**禁止 MySQL 保留字**做列名（如 `status` 可以、`order` 不行 → 用 `od_order` / `sort_no`）。
- 主键一律 `BIGINT NOT NULL AUTO_INCREMENT`（单列 `PRIMARY KEY (<x>_id)`）；不用 uuid、不用复合主键（F3 的 `od_store_quota` 例外：主键 `(store_id, quota_month)` 按设计稿）。
- 业务单号另设 `*_no VARCHAR(32) NOT NULL` + 唯一键；对外只暴露 ID，不暴露自增主键作为安全凭证。
- **跨模块只存 ID**（`store_id`、`sku_id`、`user_id`），**不建物理外键、不 JOIN 对方表**；模块内可建外键（如 `rp_suggestion_item.sug_id → rp_suggestion.sug_id`）。
- 类型：数量 `DECIMAL(14,3)`；金额 `DECIMAL(14,2)`；成本/单价 `DECIMAL(14,4)`；比例 0–1 `DECIMAL(5,4)`（`service_level`、`uplift_factor`、损耗率）；日期 `DATE`；时间 `DATETIME`（默认 CURRENT_TIMESTAMP，`Asia/Shanghai`）；布尔 `TINYINT`（0/1）；枚举 `VARCHAR(20~32)` + `CHECK`；字符串按需 `VARCHAR(32/64/100/200/500)`。
- 每表 `created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP`；需要"改"的表加 `updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`（如 `rp_param`、`od_store_quota`、`mt_metric_target`）。
- 枚举一律**大写英文 + CHECK**（如 `CHECK (status IN ('DRAFT','PUBLISHED','SUPERSEDED'))`）。
- 索引命名：`uk_*`、`idx_*`、`fk_*`；每个索引要能说出"服务哪个查询"（写在列注释或 schema 注释里）。
- `sql/fX_schema.sql`：`CREATE TABLE IF NOT EXISTS`，**不写 `DROP TABLE`、不写 `USE`**（由 `init.sh` 负责 `USE canting`），文件头写 `-- F2 rp_ 前缀：…`。
- `sql/fX_seed.sql`：**幂等**（`INSERT ... ON DUPLICATE KEY UPDATE` 或 `INSERT IGNORE`），固定主键 ID，时间用 `NOW()`/常量。
- 迁移顺序：`scripts/db/init.sh` 按 `f1_schema → f1_seed → … → f6_schema → f6_seed` 执行；**任何人不得改别人的 sql 文件**。

### 8.2 全库表清单（共 42 张，唯一权威；新增表必须先在群内登记并更新本表）

| 模块 | 表 | 实体类（Java） | 备注 |
|---|---|---|---|
| F1 | `md_store` | `Store` | 门店 |
| F1 | `md_sku` | `Sku` | 含 `std_cost`、`shelf_life_days`、`base_unit` |
| F1 | `md_unit_conversion` | `UnitConversion` | 每 SKU 仅一条 `is_base=1` |
| F1 | `md_supplier` | `Supplier` | 供应商 |
| F1 | `md_dish` | `Dish` | 菜品 |
| F1 | `md_dish_bom` | `DishBom` | 菜品-BOM 行 |
| F1 | `md_sales_daily_snapshot` | `SalesDailySnapshot` | POS 日销售快照（门店×SKU×日） |
| F1 | `md_user` | `User` | `role` 见 §2.1；`password_hash` BCrypt |
| F1 | `md_user_store` | `UserStore` | `is_default` |
| F1 | `md_user_region` | `UserRegion` | 督导区域范围 |
| F1 | `md_promo_calendar` | `PromoCalendar` | `event_type ∈ PROMO/GROUP_MEAL/HOLIDAY`；`uplift_factor` |
| F1 | `md_import_exception` | `ImportException` | `row_status ∈ OPEN/FIXED/DISCARDED` |
| F1 | `md_store_assortment` | `StoreAssortment` | 在售 SKU（缺货率分母） |
| F2 | `rp_param` | `ReplenishmentParam` | 唯一 `(store_id, sku_id, effective_date)` |
| F2 | `rp_forecast` | `DemandForecast` | 唯一 `(store_id, sku_id, forecast_date, model_version)` |
| F2 | `rp_suggestion` | `ReplenishmentSuggestion` | 唯一 `(store_id, sug_date, generate_mode, version_no)`；状态 `DRAFT/PUBLISHED/SUPERSEDED` |
| F2 | `rp_suggestion_item` | `SuggestionItem` | 唯一 `(sug_id, sku_id)`；四因素、区间、`algo_degraded` |
| F2 | `rp_backtest` | `BacktestRecord` | `mape`、`bias`、`sample_count` |
| F3 | `od_order` | `Order` | `order_no` 唯一；`order_version` 乐观锁；状态见 §4.4 |
| F3 | `od_order_line` | `OrderLine` | `suggested_qty/order_qty/approved_qty/received_qty` 四量 |
| F3 | `od_order_adjust` | `OrderAdjust` | 调量记录（原因 code + 备注 + 操作人） |
| F3 | `od_approval_rule` | `ApprovalRule` | `threshold_type ∈ AMOUNT/DEVIATION_RATE`；`approver_role` |
| F3 | `od_approval_task` | `ApprovalTask` | 状态 `PENDING/APPROVED/REJECTED` |
| F3 | `od_approval_record` | `ApprovalRecord` | 唯一 `(task_id, action)` 防重复审批 |
| F3 | `od_store_quota` | `StoreQuota` | 主键 `(store_id, quota_month)`；`amount_limit/used_amount` |
| F4 | `iv_receipt` | `Receipt` | `receipt_no` 唯一；状态 `POSTED/VOID` |
| F4 | `iv_receipt_line` | `ReceiptLine` | 验收明细（实收、拒收、差异原因） |
| F4 | `iv_batch_stock` | `BatchStock` | 唯一 `(store_id, sku_id, batch_no)`；`on_hand_qty`、`frozen_qty`、`expiry_date` |
| F4 | `iv_stock_ledger` | `StockLedger` | **只增不改**；撤销走冲正 |
| F4 | `iv_stock_count` | `StockCount` | `count_no` 唯一 |
| F4 | `iv_stock_count_line` | `StockCountLine` | 唯一 `(count_id, batch_id)` |
| F4 | `iv_loss_report` | `LossReport` | `loss_no` 唯一；金额现算不落库 |
| F4 | `iv_issue` | `Issue` | `issue_no` 唯一；状态 `POSTED/VOID` |
| F4 | `iv_issue_line` | `IssueLine` | 领用明细（按批次） |
| F5 | `al_alert_rule` | `AlertRule` | 四类规则 + 阈值字段 |
| F5 | `al_alert` | `Alert` | `active_mark` 生成列 + 唯一索引 `uk_alert_active`；`status ∈ OPEN/HANDLED/IGNORED` |
| F5 | `al_alert_handle` | `AlertHandle` | 只追加；`action ∈ HANDLE/IGNORE/TRANSFER` |
| F5 | `al_alert_notification` | `AlertNotification` | 发送状态/重试次数 |
| F6 | `mt_metric_definition` | `MetricDefinition` | 唯一 `(metric_code, formula_version)` |
| F6 | `mt_metric_target` | `MetricTarget` | 唯一 `(metric_id, store_id, target_month)` |
| F6 | `mt_metric_daily_snapshot` | `MetricDailySnapshot` | 唯一 `(metric_id, store_id, biz_date)`；`data_status` |
| F6 | `mt_report_job` | `ReportJob` | 状态 `PENDING/RUNNING/SUCCESS/FAILED`；`file_key` 可空 |

> **F1 已冻结（2026-12-31）**：`sql/f1_schema.sql` 13 张表 + `sql/f1_seed.sql`（8 账号 / 2 门店 / 6 SKU / 13 行单位换算 / 2 供应商 / 3 菜品 8 行 BOM / **近 56 天销售快照（494 行：西兰花/鸡腿肉/鸡蛋 56 天、大米 35 天、生抽 28 天、食用油 16 天）** / 4 条日历 / 12 行在售清单 / 2 条异常示例）。补充约定：`md_store` 增加 `region_id VARCHAR(16)`（区域编码，`md_user_region.region_id` 对应它，SUPERVISOR 数据范围按它算；两店均为 `R01`）；状态枚举统一 `ENABLED/DISABLED`（门店/供应商/SKU/菜品/用户），`md_sales_daily_snapshot.row_status ∈ SUCCESS/EXCEPTION`（只读有效行 `SUCCESS`）。
>
> **F2 已冻结（2026-12-31）**：`sql/f2_schema.sql` 5 张表 + `sql/f2_seed.sql`（2 门店 × 6 SKU 补货参数，2026-12-01 生效；回测不预置）。补充约定：`rp_suggestion_item` 增加解释快照列 `forecast_method / sigma / service_level / lead_time_days / moq / carton_qty / sample_weeks`；`rp_backtest.mape/bias` 用 `DECIMAL(8,4)` 存比例（0.0852 = 8.52%）；`rp_backtest.scope` 目前只写 `ALL`。
>
> 各模块表结构最终以仓库内 `sql/fX_schema.sql` 为准（首次提交后冻结）。F2 的 5 张表必须含：`rp_suggestion.version_no / generate_mode / status / published_at`、`rp_suggestion_item.forecast_id / suggest_min / suggest_max / confidence / constraint_note / algo_degraded`、`rp_forecast.model_version`。

### 8.3 MyBatis-Plus 约定

- 实体：`@TableName("rp_suggestion")`、`@TableId(value = "sug_id", type = IdType.AUTO)`；字段 lowerCamelCase 自动映射 `sug_id → sugId`（全局 `map-underscore-to-camel-case: true`）；非表字段用 `@TableField(exist = false)`。
- Mapper 继承 `BaseMapper<Entity>`，放 `module/fX/mapper/`，启动类 `@MapperScan("com.canting.module.**.mapper")`。
- 条件查询用 `LambdaQueryWrapper`；分页用 MyBatis-Plus 分页插件（`PaginationInnerInterceptor`，在 `MybatisPlusConfig` 统一配置，`page` 从 1 开始、`size` 默认 20、最大 100）。
- 自定义 SQL 写 `@Select`/XML（仅复杂聚合/生成列 upsert）；**禁止在 XML 里 JOIN 别人前缀的表**。
- 写操作只在自己 `Service` 的 `@Transactional` 内；Controller 里不得直接调 Mapper。

---

## 9. 接口契约（冻结，不得擅改）

### 9.1 统一响应信封

```json
{ "code": 0, "message": "success", "data": { }, "timestamp": "2026-12-29T08:12:33+08:00" }
```

- `code`：0 成功；非 0 见 §9.2。`message` 成功固定 `"success"`，失败给人能看懂的中文。`data` 失败可为 `null`。`timestamp`：`OffsetDateTime.now()`（+08:00）。
- 分页：`data = { "records": [], "total": 0, "page": 1, "size": 20, "pages": 0 }`；查询参数 `page`（从 1）、`size`（默认 20，最大 100）。
- 新建资源返回 **HTTP 201**（code 0）；查询/更新 200；删除/状态类操作 200。
- 所有请求/响应 JSON 字段 **lowerCamelCase**；枚举值大写英文；日期 `yyyy-MM-dd`；时间 `yyyy-MM-ddTHH:mm:ss+08:00`；金额/数量为 JSON number（不用字符串）。
- 单条/批量失败都要带 `code`；不允许返回裸对象或 Spring 默认错误体（`/error`）。

### 9.2 错误码表（**编码新增冻结**）

| HTTP | code | 含义 | 何时用 |
|---|---|---|---|
| 200 / 201 | 0 | 成功 | — |
| 400 | 40000 | 参数校验失败 | 缺必填、类型/格式错、JSON 解析失败、`@Valid` 不通过 |
| 401 | 40100 | 未登录 / 令牌无效或过期 | 无 `Authorization`、签名错、过期 |
| 403 | 40300 | 无权限 / 越权访问 | 角色不允许、storeId 不在授权范围、非当前审批人 |
| 404 | 40400 | 资源不存在 | orderId/alertId/sugId 查不到 |
| 409 | 40900 | 状态冲突 / 幂等冲突 | 重复审批、状态不允许、`receiptNo` 内容冲突、乐观锁失败、并发修改 |
| 422 | 42200 | 业务规则不满足 | MOQ 非箱规整数倍、服务水平越界、生效日期早于今天、超出预算业务规则等 |
| 500 | 50000 | 系统内部错误 | 未预期异常（日志打 ERROR 堆栈，不把堆栈返回前端） |
| 503 | 50300 | 依赖服务不可用 | 算法服务超时且降级不可用（如手动重算失败） |

后端统一抛 `new BizException(ErrorCode.XXX, "中文说明")`，由 `GlobalExceptionHandler` 转成上面的 HTTP+code+message；前端只按 `code` 分支，不按 `message` 分支。

### 9.3 认证与鉴权

- `POST /api/v1/auth/login`（F1）：`{ "username": "manager", "password": "123456" }` → `data` 含 `token`、`userId`、`displayName`、`role`、`storeIds`、`regionIds`；`GET /api/v1/auth/me` 返回当前用户。
- JWT：HS256，`sub` = userId（字符串），`role`、`storeIds`（数字数组）、`regionIds`（**字符串数组**，如 `["R01"]`），`exp` = 12h；`storeIds` 是「可访问门店」：全局角色（ADMIN/PLANNER/BUYER/FINANCE）= 全部门店；SUPERVISOR = 负责区域内门店（`md_store.region_id`）；MANAGER/CHEF/CLERK = `md_user_store` 授权门店。请求头 `Authorization: Bearer <token>`。
- Spring Security 放行名单：`/api/v1/auth/login`、`/swagger-ui.html`、`/swagger-ui/**`、`/v3/api-docs/**`、`/error`；其余 `/api/**` 全部需要 Bearer 登录。（`/algo/**` 在 8500 的 FastAPI 上，与 Spring Security 无关。）
- 过滤器：`common/security/JwtAuthenticationFilter` 解析 token → 放入 `SecurityContext`；业务里用 `CurrentUser.get()`（userId、role、storeIds、regionIds）做数据范围判断。
- FastAPI：**只**校验 `X-Algo-Token`（常量时间比较，`secrets.compare_digest`），不认 JWT、不认用户。

### 9.4 跨模块门面契约（`com.canting.common.api` + `com.canting.common.dto`；只增不改）

| 接口（实现方） | 方法签名（返回） | 调用方 | 关键口径 |
|---|---|---|---|
| `MasterQueryApi`（F1） | `StoreDto store(Long storeId)`；`List<StoreDto> stores()`；`SkuDto sku(Long skuId)`；`List<SkuDto> skus(Long storeId, String status)`；`BomDto bom(Long dishId)`；`List<SalesDailyDto> salesDaily(Long storeId, Long skuId, LocalDate from, LocalDate to)`；`List<CalendarEventDto> calendar(Long storeId, LocalDate from, LocalDate to)`；`List<Long> assortment(Long storeId, LocalDate date)`；`UserDto user(Long userId)`；`List<UserDto> users(String role, String status)`（两个参数可为 null；另有 `default List<UserDto> users()` = 全部用户） | F2–F6 | `SkuDto` 含 `unitConversions`、`stdCost`、`baseUnit`、`shelfLifeDays`；`salesDaily` 缺日返回 0 或空（调用方补 0）；`assortment` 返回当日应售 skuId 列表 |
| `ReplenishmentQueryApi`（F2） | `SuggestionDto suggestion(Long storeId, LocalDate sugDate)`；`ParamDto params(Long storeId, Long skuId)`；`List<AdoptionFactDto> adoptionFacts(Long storeId, LocalDate from, LocalDate to)` | F3、F6 | 只返回 `PUBLISHED` 版本；`SuggestionDto.items[]` 含 `itemId, skuId, suggestQty, suggestMin, suggestMax, forecastQty, safetyStock, availableQty, inTransitQty, netDemand, confidence, constraintNote, algoDegraded`；无建议返回 `null`（不要抛 404 给门面调用方） |
| `OrderQueryApi`（F3） | `List<OrderLineDto> orderLines(Long orderId)`；`InTransitDto inTransit(Long storeId, Long skuId)`；`OrderSummaryDto summary(Long storeId, LocalDate from, LocalDate to)`；`ReceiptResultDto applyReceiptResult(ReceiptResultCmd cmd)` | F4、F2、F5、F6 | `inTransit` 只算"已提交/已批准、未全部收货"的量；`applyReceiptResult` 按 `receiptNo` 幂等（重复返回上次结果，内容冲突抛 `BizException(409)`），回写 `received_qty` 并推进 `PARTIALLY_RECEIVED / RECEIVED` |
| `InventoryQueryApi`（F4） | `BigDecimal availability(Long storeId, Long skuId)`；`List<DailyUsageDto> usage(Long storeId, Long skuId, LocalDate from, LocalDate to)`；`List<BatchDto> batches(Long storeId, Long skuId, boolean availableOnly)`；`LossCostDto lossCost(Long storeId, LocalDate date)` | F2、F5、F6 | `availability` 已扣预留/冻结；`lossCost` 返回 `lossAmount/rawCostAmount/inventoryCostValue/cogs` |
| `AlertQueryApi`（F5） | `List<ShortageFactDto> shortageFacts(Long storeId, LocalDate date)` | F6 | `{ storeId, skuId, isShortage, deficitQty }`，按门店×SKU 去重 |

门面规则：接口与 DTO 放 `common/api`、`common/dto`；实现放各模块 `api/` 包并加 `@Service`；**禁止**注入对方 Mapper/ServiceImpl；门面方法只读（唯一写命令是 `applyReceiptResult`）；新增方法必须先在群里说一声由 PM 改 `common/api`（其他人不得改 common）。门面实现不得调用本模块 Controller，不得依赖 HTTP。

**common.dto 字段定稿（v1.5：F1、F2 门面已实现；Inventory/Order/Alert 三个门面接口与 DTO 已由 PM 建好，待 F4/F3/F5 在各自 `api/` 包提供 `@Service` 实现；只增不改）**

| DTO | 字段（JSON lowerCamelCase） |
|---|---|
| `StoreDto` | `storeId, storeCode, storeName, storeType, city, regionId, openDate, status` |
| `UnitConversionDto` | `fromUnit, toUnit, factor, isBase` |
| `SkuDto` | `skuId, skuCode, skuName, categoryCode, baseUnit, shelfLifeDays, supplierId, supplierName, status, stdCost, unitConversions[]`（`unitConversions` 每 SKU 至少 1 条，`isBase=true` 的是基本单位行） |
| `BomDto` / `BomLineDto` | `BomDto`: `dishId, dishCode, dishName, items[]`；`BomLineDto`: `bomId, skuId, skuName, qtyPerDish, unit, lossRate, isOptional` |
| `SalesDailyDto` | `storeId, skuId, saleDate, qtySold, salesAmount`（只取 `row_status=SUCCESS`） |
| `CalendarEventDto` | `calendarId, storeId, eventDate, eventType, eventName, upliftFactor, note` |
| `UserDto` | `userId, username, displayName, role, status, storeIds[], regionIds[]`（`regionIds` 为字符串如 `R01`；不含密码哈希） |
| **F2 门面（已实现）** `SuggestionDto` | `sugId, storeId, sugDate, generateMode, versionNo, status, publishedAt, items[]`；`SuggestionItemDto`: `itemId, skuId, skuName, suggestQty, suggestMin, suggestMax, forecastQty, safetyStock, availableQty, inTransitQty, netDemand, confidence, constraintNote, algoDegraded` |
| `ParamDto` | `paramId, storeId, skuId, leadTimeDays, serviceLevel, moq, cartonQty, avgWindowDays, effectiveDate, isActive`（当前今天生效的最新一条；无则 null） |
| `AdoptionFactDto` | `storeId, sugDate, skuId, suggestQty, forecastQty, actualQty`（`actualQty=null` 表示该日尚无销售快照） |
| **F4 门面（待实现）** | `InventoryQueryApi`：`BigDecimal availability(storeId, skuId)`；`List<DailyUsageDto> usage(storeId, skuId, from, to)`；`List<BatchDto> batches(storeId, skuId, availableOnly)`；`LossCostDto lossCost(storeId, date)`。`DailyUsageDto`: `storeId, skuId, bizDate, usageQty`；`BatchDto`: `batchId, batchNo, skuId, expiryDate, availableQty, firstReceivedAt`；`LossCostDto`: `storeId, bizDate, lossAmount, rawCostAmount, inventoryCostValue, cogs` |
| **F3 门面（待实现）** | `OrderQueryApi`：`List<OrderLineDto> orderLines(orderId)`；`InTransitDto inTransit(storeId, skuId)`；`OrderSummaryDto summary(storeId, from, to)`；`ReceiptResultDto applyReceiptResult(ReceiptResultCmd cmd)`。`OrderLineDto`: `orderLineId, orderId, orderNo, skuId, suggestedQty, orderQty, approvedQty, receivedQty, unitCost`；`InTransitDto`: `storeId, skuId, qty, expectedDate`；`OrderSummaryDto`: `storeId, from, to, orderCount, totalAmount`；`ReceiptResultCmd`: `receiptNo, orderId, storeId, lines[]`（`ReceiptResultLineCmd`: `orderLineId, skuId, receivedQty`）；`ReceiptResultDto`: `receiptNo, orderId, orderStatus, duplicate, appliedAt` |
| **F5 门面（待实现）** | `ShortageFactDto`: `storeId, skuId, isShortage, deficitQty` |

口径：`store()/sku()/bom()/user()` 查不到返回 `null`；`stores()/skus()/salesDaily()/calendar()/assortment()/users()` 查不到返回空列表；`skus(storeId, status)` 的 `storeId` 非空 = 只返回该门店当日有效且在售的 SKU；`calendar` 的 `from/to` 可为 null；`assortment` 的 `date` 为 null 取今天（Asia/Shanghai）。`MasterQueryApiImpl` 已实现于 `module/f1/api/`，`ReplenishmentQueryApiImpl` 已实现于 `module/f2/api/`，均不做用户数据范围校验（由调用方负责）。F2 的 `SuggestService` 通过 `ObjectProvider` 取 `InventoryQueryApi`/`OrderQueryApi`：**F3/F4 实现未接入时可用库存与在途按 0 处理并 WARN**（接口落地后自动生效，不改 F2 代码）。

### 9.5 对外 REST 接口总表（前缀与资源名冻结；已定稿的按此，未列细节的由负责人补齐并登记）

| 模块 | 方法与路径 | 说明 |
|---|---|---|
| F1 | `POST /api/v1/auth/login`、`GET /api/v1/auth/me` | 登录、当前用户 |
| F1 | `GET /api/v1/master/stores`、`GET /api/v1/master/stores/{storeId}` | 门店 |
| F1 | `GET /api/v1/master/skus?storeId=&status=`、`GET /api/v1/master/skus/{skuId}` | SKU（含单位换算、`stdCost`）；`storeId` 非空=该门店当日在售 SKU；`status` 可过滤 `ENABLED/DISABLED` |
| F1 | `GET /api/v1/master/boms?dishId=`、`GET /api/v1/master/suppliers` | BOM、供应商 |
| F1 | `GET /api/v1/master/sales-daily?storeId=&skuId=&from=&to=` | 销售日快照 |
| F1 | `GET /api/v1/master/calendar?storeId=&from=&to=` | 促销/团餐日历 |
| F1 | `GET /api/v1/master/assortment?storeId=&date=` | 当日应售 SKU |
| F1 | `GET /api/v1/master/users?role=&status=` | 用户列表（**仅 ADMIN**，其他角色 403+40300；不含密码） |
| F1 | 写接口（门店/SKU/BOM/供应商/日历的 POST/PUT、POS 导入） | F1 按用例定稿；建议导入 `POST /api/v1/master/sales-daily/import`（multipart）；路径必须 `/api/v1/master/**` 且写进 Swagger |
| F2 | `GET /api/v1/replenishment/suggestions?storeId=&sugDate=` | 取当日 PUBLISHED 建议头+明细；无建议 404（REST 层） |
| F2 | `POST /api/v1/replenishment/suggestions/recalculate` | 手动重算，`{storeId, sugDate}`；同步 ≤8s；失败 503 |
| F2 | `GET /api/v1/replenishment/params?storeId=&skuId=`、`PUT /api/v1/replenishment/params/{paramId}` | 查/改补货参数（改→新版本） |
| F2 | `GET /api/v1/replenishment/backtests?storeId=&from=&to=`、`POST /api/v1/replenishment/backtests` | 回测记录 |
| F3 | `POST /api/v1/orders` | 从建议生成订货单草稿（`{storeId, sugDate}`） |
| F3 | `PATCH /api/v1/orders/{orderId}/lines` | 调整行数量（带原因 code/备注） |
| F3 | `POST /api/v1/orders/{orderId}/submit` | 提交（校验额度/偏离率，进入 SUBMITTED 或 PENDING_APPROVAL） |
| F3 | `GET /api/v1/orders?storeId=&status=&page=&size=`、`GET /api/v1/orders/{orderId}` | 列表/详情（含 lines 与审批记录） |
| F3 | `GET /api/v1/orders/approvals?assigneeUserId=&status=` | 待办/已办 |
| F3 | `POST /api/v1/orders/approvals/{taskId}/decision` | 审批决定 `{decision: APPROVE 或 REJECT, note}` |
| F3 | `GET /api/v1/orders/approval-rules`、`PUT /api/v1/orders/approval-rules` | 规则与额度 |
| F4 | `/api/v1/inventory/batches`、`/ledger`、`/receipts`、`/issues`、`/stock-counts`、`/loss-reports` | 查询用 GET（分页/筛选）；新建用 POST（如 `POST /api/v1/inventory/receipts` 验收过账）；领用 `POST /api/v1/inventory/issues`（FEFO 推荐可先 `POST /api/v1/inventory/issues/allocate`）；细节由 F4 在 Swagger 定稿，前缀与资源名不改 |
| F5 | `GET /api/v1/alerts/rules`、`POST /api/v1/alerts/rules`、`PUT /api/v1/alerts/rules/{ruleId}` | 规则 |
| F5 | `GET /api/v1/alerts?status=&alertType=&assigneeUserId=&page=&size=`、`GET /api/v1/alerts/{alertId}` | 列表/详情（含处理记录） |
| F5 | `POST /api/v1/alerts/{alertId}/handling` | `{action: HANDLE / IGNORE / TRANSFER, content, toAssigneeUserId}` |
| F6 | `GET /api/v1/dashboard/overview?storeIds=&dateFrom=&dateTo=&metricCodes=` | 看板总览（6 指标 + 目标 + 状态） |
| F6 | `GET /api/v1/dashboard/metrics/{metricCode}/trend?storeIds=&dateFrom=&dateTo=&grain=day / week / month` | 趋势/下钻 |
| F6 | `GET /api/v1/dashboard/targets`、`PUT /api/v1/dashboard/targets` | 指标目标 |
| F6 | `POST /api/v1/dashboard/reports`、`GET /api/v1/dashboard/reports?status=`、`GET /api/v1/dashboard/reports/{jobId}/download` | 报表任务与下载（XLSX 二进制流，需登录且校验门店范围） |

> **F1 最小集已实现（2026-12-31）**：`POST /api/v1/auth/login`、`GET /api/v1/auth/me` + `/api/v1/master/**` 10 个只读 GET（stores、stores/{storeId}、skus、skus/{skuId}、boms、suppliers、sales-daily、calendar、assortment、users）；主数据写接口与 POS 导入待 F1 后续补。主数据读接口：所有登录角色可读；数据范围=JWT `storeIds`（全局角色全部门店，其他角色仅授权门店），越权返回 403+40300；`/master/users` 仅 ADMIN。登录失败统一 401+40100「用户名或密码错误」，停用账号 403+40300。
>
> **F2 已实现（2026-12-31）**：6 个接口全部可用。补充：`GET /params` 返回该店全部参数版本（按 skuId 升序、生效日期降序；`skuId` 可选过滤），前端按 `effectiveDate ≤ 今天` 取生效版、`> 今天` 取待生效版；`PUT /params/{paramId}` 请求体 `{serviceLevel, leadTimeDays, moq, cartonQty, avgWindowDays, effectiveDate}`（服务水平 0.80–0.99、提前期 1–7、MOQ 为箱规整数倍、窗口 7–56、生效日期不早于今天，违反 422/42200），同 (store,sku,effectiveDate) 已存在则更新该版本否则插新行，返回 `{paramId, versionOf, ...}`；`POST /suggestions/recalculate` 返回 `{sugId, storeId, sugDate, generateMode, versionNo, status, supersededSugId, itemCount}`，同店同日 versionNo 递增、旧 PUBLISHED 置 SUPERSEDED；算法失败时用 Java 降级仍返回 200（`algoDegraded=true`、note 含「算法服务不可用，已降级」）；`GET /backtests?storeId=&from=&to=` 按 `end_date` 过滤；`POST /backtests` 请求体 `{storeId, startDate, endDate}`（区间至少 28 天，失败 422；算法不可用 503），返回 rp_backtest 记录（mape/bias 为比例）。角色：查看建议 ADMIN/PLANNER/SUPERVISOR/MANAGER/CHEF；重算 = 上述去 CHEF；参数查看 ADMIN/PLANNER/SUPERVISOR/MANAGER；参数修改、回测 ADMIN/PLANNER；越权门店 403+40300。
>
> 以上是本表 v1.0 已登记的接口；**任何新增/改名/改参数**必须在 PR 描述里写清并同步更新本表（PM 合并），前端只能调用本表登记的接口。

### 9.6 FastAPI 算法接口（唯一入口，无数据库）

| 项目 | 内容 |
|---|---|
| 基址 | `http://localhost:8500`，前缀 `/algo/v1`，鉴权头 `X-Algo-Token`；`GET /algo/health` 免 token |
| 请求/响应格式 | JSON，字段 lowerCamelCase；Pydantic v2 模型；响应直接返回业务 JSON（不用 Result 信封，由 Spring 包装） |
| `POST /algo/v1/replenishment/suggest` | 入：`{storeId, sugDate, skus:[{skuId, history:[{date,qty}], events:[{date,eventType,upliftFactor}], param:{leadTimeDays, serviceLevel, moq, cartonQty, avgWindowDays, safetyDays?}, availableQty, inTransitQty, batchInfo:{earliestExpiryDate, earliestBatchQty}}]}`；出：`{items:[{skuId, forecastQty, lowerQty, upperQty, forecastMethod, safetyStock, targetStock, netDemand, suggestQty, suggestMin, suggestMax, confidence, constraintNote}]}` |
| `POST /algo/v1/replenishment/backtest` | 入：`{items:[{skuId, samples:[{date, actual, pred}]}]}`；出：`{items:[{skuId, mape, bias, sampleCount}]}` |
| `POST /algo/v1/inventory/fefo-allocate` | 入：`{demandQty, today, batches:[{batchId, batchNo, expiryDate, availableQty, firstReceivedAt}]}`；出：`{allocations:[{batchId, qty}], shortageQty}` |
| `POST /algo/v1/alert/evaluate` | 入：`{bizDate, items:[{storeId, skuId, alertType, threshold:{avgWindowDays, safetyDays?, expiryDays?, maxStockDays?, recentWindowDays?, baselineWindowDays?, deviationThresholdPct?}, facts:{availableQty, inventoryQty, batches:[{expiryDate, qty}], dailyUsage:[{date, qty}]}}]}`；出：`{results:[{storeId, skuId, alertType, triggered, triggerValue, triggerUnit, detail}]}` |
| `GET /algo/health` | `{"status":"ok","version":"1.0.0"}` |

校验失败返回 FastAPI 默认 422（Spring 侧把 4xx/5xx 一律视为算法失败走降级/报错）；**算法服务不做业务鉴权、不连数据库、不记用户操作**。

**实现补充（v1.5，F2 已实现，`FastAPIProject` 15 个 pytest 全过）**：`/suggest` 的 `SuggestItem` 额外返回 `sigma`、`sampleWeeks`（解释与落库快照用）；`SkuInput` 额外接受可选 `categoryDailyAvg`（冷启动同品类日均，缺省回退自身历史）；`/backtest` 输出 `mape`/`bias` 为比例（0.1333 = 13.33%），`actual<=0` 的样本不参与（`sampleCount` 只计 `actual>0`）。Spring 侧 `ForecastClient` 必须用 Spring 的 `ObjectMapper` 序列化（`LocalDate` 写成 `"yyyy-MM-dd"`；RestClient 默认转换器会把 LocalDate 写成 `[2027,1,1]` 数组，FastAPI 报 422）。

---

## 10. 编码规范（Java / Python / Vue / SQL）

### 10.1 Java（Spring Boot 3.2 / Java 17）

- 分层：`Controller（边界类：参数校验、权限、返回 Result）→ Service（业务编排、事务）→ Mapper（数据）`；Controller 不写业务、不直接调 Mapper；Service 不返回 Entity 给 Controller，统一转 DTO/Response。
- 依赖注入：**构造器注入**（`@RequiredArgsConstructor` + `private final`），禁止字段 `@Autowired`。
- 注解：`@RestController` + `@RequestMapping("/api/v1/replenishment")`；`@Validated`/`@Valid`；`@Transactional(rollbackFor = Exception.class)` 加在 Service 的写方法；`@Scheduled(cron = "...", zone = "Asia/Shanghai")`；`@Slf4j`。
- 参数校验：`jakarta.validation` 注解（`@NotNull`、`@NotBlank`、`@Min`、`@DecimalMin`、`@Pattern`）放在 `XxxRequest`；跨字段规则（MOQ 是箱规整数倍、日期先后）在 Service 里用 `BizException(ErrorCode.BIZ_RULE, …)` 抛。
- 异常：只用 `BizException`（业务）与框架异常；不要 `catch (Exception e) {}` 吞异常；降级处 `catch` 后必须 `log.warn("…", e)` 并设置降级标记。
- Lombok：`@Data`/`@Getter`/`@Setter`/`@Builder`/`@Slf4j` 可用；禁止 `@SneakyThrows`。
- 数值：金额/数量用 `BigDecimal`（`RoundingMode.HALF_UP`），禁止 `double` 算钱；除法注意除零；比较用 `compareTo`。
- 时间：业务日期 `LocalDate`；时间戳 `LocalDateTime`（DB）/`OffsetDateTime`（对外）；`LocalDate.now(ZoneId.of("Asia/Shanghai"))`，不要用默认时区。
- 集合/流：空返回 `Collections.emptyList()` 而不是 `null`；`Optional` 只用于返回值；`Stream` 不要在里面写业务副作用。
- 日志：`log.info("生成补货建议 storeId={} sugDate={} skus={}", …)`、`log.warn("算法服务超时，已降级 …")`、`log.error("…", e)`；禁止 `System.out.println`；禁止把 token、密码、完整身份证/手机号打日志。
- 注释：类/公共方法写 Javadoc（中文一句话 + 参数/返回值含义）；只写"为什么"不写"是什么"；`// TODO(F2-孟远): 原因` 仅允许短期且必须在 PR 里列出；禁止保留 `Generated by ...` 头注释、作者署名、`// AI 生成`。
- 禁止：`select *`（用 MP 或明确列）；在 Controller/SQL 里拼字符串（用占位符）；`new Thread` / 自建 `ExecutorService`（用 Spring 的）；跨模块 `@Autowired` 别人 Mapper/Service；在 `common` 放业务逻辑。
- 示例（Controller 样板，照此风格）：

```java
@RestController
@RequestMapping("/api/v1/replenishment")
@RequiredArgsConstructor
@Tag(name = "F2 补货建议")
public class ReplenishmentController {
    private final SuggestService suggestService;

    @GetMapping("/suggestions")
    @Operation(summary = "查询某门店某日的补货建议")
    public Result<SuggestionResponse> suggestions(@RequestParam Long storeId, @RequestParam LocalDate sugDate) {
        return Result.ok(suggestService.getPublished(storeId, sugDate));
    }

    @PostMapping("/suggestions/recalculate")
    public Result<SuggestionResponse> recalculate(@RequestBody @Valid RecalculateRequest req) {
        return Result.ok(suggestService.recalculate(req.getStoreId(), req.getSugDate(), CurrentUser.get().userId()));
    }
}
```

### 10.2 Python / FastAPI（Python 3.12）

- 风格：PEP 8，ruff 默认规则；4 空格；行宽 ≤ 100；类型注解必写（函数参数、返回值、Pydantic 字段）。
- 结构：`routers/*.py` 只做参数接收/调用纯函数/返回；计算逻辑写成模块内 `def _xxx(...)` 纯函数（不读全局状态、不 print），便于 pytest 单测；不在路由里 `import` 别的路由。
- 模型：Pydantic v2（`BaseModel`、`Field(ge=…, le=…)`、`Literal[...]` 枚举）；字段名 lowerCamelCase（与契约一致，Python 侧直接写 `leadTimeDays` 这种字段名，避免 alias 混乱）；请求/响应模型放 `core/schemas_fX.py`。
- 路由：`APIRouter(prefix="/algo/v1/replenishment", tags=["f2"])`；鉴权用 `Depends(verify_token)`（读 `X-Algo-Token`）；`main.py` 只 include_router。
- 异常：数值非法抛 `HTTPException(422, detail="…")`；内部 bug 让它 500；**不要**返回 `{"code":…}` 信封。
- 数值：用 `math.ceil` 前先四舍五入到 1e-9 防浮点误差（如 `ceil(q - 1e-9)`）；`float` 输出保留 3 位（`round(x, 3)`）；不要用整数除法。
- 日志：`logger = logging.getLogger("algo.f2")`，`logger.info/warning`；不 print。
- 依赖：只允许 `fastapi`、`pydantic`、`numpy`、`uvicorn`（运行）与 `pytest`、`httpx`（测试）；新增依赖报 PM。
- 测试：`tests/test_f2_replenishment.py` 用 `fastapi.testclient.TestClient` + 固定 fixtures，断言具体数值（报告 §5.2 的算例：西兰花 24/6/30/12、区间 10–18）。

### 10.3 SQL

- 只写自己前缀；`sql/fX_schema.sql` 用 `CREATE TABLE IF NOT EXISTS`、索引/约束写在建表语句里；表/列必须有 `COMMENT`。
- 时间默认值用 `CURRENT_TIMESTAMP`；布尔 `TINYINT NOT NULL DEFAULT 0`；枚举用 `VARCHAR` + `CHECK`。
- 种子：固定主键、幂等（`INSERT IGNORE` 或 `ON DUPLICATE KEY UPDATE`）；**种子里的演示数据口径见 §2.4 与 §4**（门店/SKU/用户/密码）。
- 事务内不改别人表；不用存储过程/触发器/事件；生成列仅 F5 `active_mark` 用法（照设计稿）。
- 提交前必须在本机 MySQL 8 跑一遍：`mysql -uroot -p < sql/fX_schema.sql` 与 `init.sh` 两次执行均不报错（幂等）。

---

## 11. 前端统一规范（UI 与工程）

### 11.1 视觉基线（取自 F2 原型 v3，全组沿用）

- 设计 token（`src/assets/styles/tokens.css`，**不得在组件里写死色值**）：

```css
:root{
  --c-side:#13261f; --c-side-text:#9db3a8; --c-side-dim:#6e8479;
  --c-pri:#1e7a59; --c-pri-d:#176147; --c-pri-soft:#e8f2ed;
  --c-bg:#f2f4f2; --c-surface:#ffffff; --c-line:#e1e7e2; --c-line-soft:#eef2ee;
  --c-text:#1d2c26; --c-text-2:#41524b; --c-muted:#71817a;
  --c-amber:#a9651b; --c-amber-soft:#fbf1e2; --c-red:#a8402f; --c-red-soft:#f9e9e5;
  --r-card:6px; --r-ctl:4px;
  --font-sans:"Microsoft YaHei UI","Microsoft YaHei","DengXian","PingFang SC",sans-serif;
  --font-num:"Bahnschrift","DIN Alternate","Segoe UI",Arial,sans-serif;
  --layout-side:184px; --layout-top:54px;
}
```

- 布局：左深墨绿侧栏 184px（顶部 logo 麦穗图标 + "青禾餐饮 / 智能补货"，分组导航，底部固定门店与登录人），顶栏 54px（门店/日期选择、通知铃、头像+姓名角色），内容区 padding 12px 24px、底色 `--c-bg`；卡片白底、1px `--c-line`、圆角 6px、无阴影/无渐变。
- 字体：标题 20–21px 600；正文 12.5px；KPI 数值 24–25px Bahnschrift；表格数字用 Bahnschrift + `font-variant-numeric: tabular-nums`。
- 组件：**Element Plus** 为主（`el-table` 建议用 `size="small"` 或自写表格达到原型的密度；`el-drawer`、`el-dialog`、`el-form`、`el-tag`）；主色映射 `--el-color-primary: var(--c-pri)`；状态用轻底徽标（`StatusTag.vue`：绿=成功/高、琥珀=警示/中、红=低/异常、灰=中性/冷启动）；图表用 ECharts（`BaseChart.vue` 封装，色板取 `--c-pri`、`#a9c9b8`、`#c4842f`、`#e7ece8`）。
- 页面必须包含：`PageHeader`（标题+副信息+右侧按钮）、必要时 KPI `StatCard` 行、主内容卡片、空状态与加载骨架（`el-skeleton`）、错误提示（`ElMessage`）。
- 交互：所有列表行可点击选中（高亮 `--c-pri-soft` + 左侧 3px `--c-pri`）；写操作有确认与成功提示；危险操作（删除/作废/驳回）二次确认；表单校验就地显示中文错误。
- 分辨率：桌面优先，最小 1200×720 不横向滚动；表格列多时用横向滚动或隐藏次要列。

### 11.2 前端工程约定

- 只改 `views/<自己模块>/`、`api/<自己>.ts`、`types/<自己>.ts`、`router/modules/<自己>.ts`、`components/<自己模块>/`、自己的 store；公共文件（`api/request.ts`、`layouts/*`、`AppSidebar.vue`、`AppTopbar.vue`、`tokens.css`、`main.css`、`router/index.ts`、`main.ts`、`vite.config.ts`、`package.json`）由 PM 维护。
- `src/api/request.ts`（PM 实现）统一：`baseURL: '/api/v1'`；请求拦截加 `Authorization: Bearer`；响应拦截：HTTP 200/201 且 `code===0` → 返回 `data`；`code!==0` → `ElMessage.error(message)` 并 `Promise.reject`；HTTP 401 → 清 token 跳 `/login`；403 → 提示无权限。业务代码里**不再手写 axios**。
- `src/api/<模块>.ts` 每个方法带 TS 类型（从 `src/types/<模块>.ts` 导入），函数名 camelCase + 动词（`listSuggestions`、`recalculate`、`getParams`、`updateParam`、`submitOrder`、`submitHandling`…）。
- 路由：`src/router/modules/<模块>.ts` 默认导出 `RouteRecordRaw[]`，每条路由 `meta: { title: '补货建议', roles: ['ADMIN','PLANNER','SUPERVISOR','MANAGER','CHEF'], menu: true, icon: 'List' }`；路由守卫按 `auth` store 的 token/role 校验，无 token → `/login`，无角色 → `/403` 或首页。
- store：`useAuthStore`（F1：token、用户信息、`login()`、`logout()`、`isRole()`、`storeIds`）；`useAppStore`（PM：`currentStoreId`、`bizDate`，持久化到 localStorage）；模块 store 按需建。
- 页面标题在 `router.afterEach` 中设为 `${meta.title} · 青禾餐饮`。
- 禁止：在组件里直接 `import axios`、直连 `:8500`、`fetch('/algo/...')`；用 `any` 类型（可 `unknown` + 断言）；在多个页面复制同一业务组件（放 `components/` 复用）；用 `el-message-box` 以外的 `window.confirm`。
- 交付前必须 `npm run type-check` 与 `npm run build` 通过（由本人跑），页面在浏览器实际点一遍无 console 报错。

### 11.3 页面清单（路由与视图文件一一对应）

| 路由 | 视图（`src/views/...`） | 模块 | 角色（menu 可见） |
|---|---|---|---|
| `/login` | `login/LoginView.vue` | F1 | 未登录 |
| `/master/stores`、`/master/skus`、`/master/suppliers`、`/master/calendar`、`/master/import` | `master/StoreListView.vue`、`SkuBomView.vue`、`SupplierListView.vue`、`CalendarView.vue`、`PosImportView.vue` | F1 | ADMIN、PLANNER |
| `/replenishment/suggestions`、`/replenishment/params`、`/replenishment/backtests` | `replenishment/SuggestionListView.vue`、`ParamListView.vue`、`BacktestView.vue` | F2 | ADMIN、PLANNER、SUPERVISOR、MANAGER、CHEF（参数页：ADMIN/PLANNER 可写） |
| `/orders`、`/orders/:orderId`、`/orders/approvals`、`/orders/approval-rules` | `orders/OrderListView.vue`、`OrderEditView.vue`、`ApprovalTaskView.vue`、`ApprovalRuleView.vue` | F3 | 见 §2.3 |
| `/inventory/receipts`、`/inventory/receipts/new`、`/inventory/issues`、`/inventory/counts`、`/inventory/losses`、`/inventory/ledger` | `inventory/ReceiptListView.vue`、`ReceiptEditView.vue`、`IssueListView.vue`、`StockCountView.vue`、`LossReportView.vue`、`StockLedgerView.vue` | F4 | 见 §2.3 |
| `/alerts`、`/alerts/rules` | `alerts/AlertListView.vue`、`AlertRuleView.vue` | F5 | 见 §2.3 |
| `/dashboard`、`/dashboard/trend`、`/dashboard/reports` | `dashboard/DashboardView.vue`、`MetricTrendView.vue`、`ReportCenterView.vue` | F6 | 见 §2.3 |

默认路由：`/` → 按角色跳转（MANAGER/CHEF/CLERK → `/replenishment/suggestions`；PLANNER/ADMIN/SUPERVISOR → `/dashboard`；FINANCE → `/dashboard`；BUYER → `/orders`）。

---

## 12. AI 协作规范（给每位成员的 AI）

### 12.0 让 AI 先读什么（入仓约定）

- 仓库根目录 `AGENTS.md` 会被 Codex / Cursor / Copilot 等工具**自动读取**：它是 ≤1 页摘要（红线 + 模块目录速查 + 工作流 + 指向本文件）。新会话先让它读 `AGENTS.md`，再读本文件的相关小节（§0.4 的最小必读集）——不必每次喂全文。
- Claude Code：本地把 `AGENTS.md` 复制成 `CLAUDE.md`（或在 CLAUDE.md 写 `@AGENTS.md`）；支持 `@` 引用的工具直接 `@docs/CODING_GUIDE.md`。
- 会话第一句固定："先读 AGENTS.md 和 docs/CODING_GUIDE.md 的 §0 / §3.<我的模块> / §6 / §9 / §12，然后复述：我的模块、我能改的目录、禁止改动清单；等我确认再动手。"
- 换新会话 / 上下文被压缩后，**重新读一遍** `AGENTS.md`（别靠记忆里的旧口径）。
- `docs/CODING_GUIDE.md`、`AGENTS.md`、`README.md` 只有 PM 改；你发现要改，在群里提，由 PM 改并升版本号。

### 12.1 AI 可以做的

- 在**本人模块目录**内生成/修改代码、SQL、测试、类型、API 封装、页面与组件（指南 §6 规定的位置）。
- 给出改动计划、解释契约用法、补单元测试、按本指南做自查。
- 生成 Mermaid 图/文档片段（用于报告附录），但不得改代码里的契约。

### 12.2 AI 不能做的（发现即打回）

1. 改 `common/**`、`pom.xml`、`application.yml`、`package.json`、`vite.config.ts`、`src/main.ts`、`src/api/request.ts`、`src/router/index.ts`、公共 layout/侧栏/顶栏、`main.py`、`security.py`、`requirements.txt`；也不得改别的 `module/f*`、`sql/f*`、`views/<别人>/`。
2. 新造表/字段/枚举值/角色/错误码/接口路径；更改已定稿的类名、方法签名、JSON 字段名、URL。
3. 引入新依赖、新中间件（Redis/MQ/Elasticsearch/Sa-Token/其它 UI 库/其它图表库）。
4. 用"本地 mock 数据"冒充真实接口交付（联调前允许在前端 `src/api` 里写带注释的 `mock` 分支，但必须用 `import.meta.env.DEV && VITE_USE_MOCK==='true'` 控制，并在提交说明里写清，且不得进入 main 合并后的默认路径）。
5. 写"简化/示例/伪代码/TODO/省略"当交付；把异常吞掉返回空；用 `System.out` / `print` 调试留在代码里。
6. 编造业务数字、市场规模、客户案例；在代码注释里写与指南冲突的口径。
7. 改别人的 git 提交历史、强制推送 `main`、把 `.env`/密钥/大文件提交进仓库。

### 12.3 使用流程（每次让 AI 干活都照此）

1. 打开自己的模块，先 `git pull --rebase origin main`；
2. 用 §0.2 模板 + 本轮任务 + 相关文件路径（如 `@file ...`）发给 AI；
3. 看 AI 的「改动文件清单」是否符合 §6 与你的模块边界，不符合直接让它改；
4. 应用改动 → 本地跑最小验证（见下）→ 自己读一遍 diff；
5. 通过后按 §13 提交；**AI 的采纳/驳回记到报告附录（见 12.4）**；
6. 遇到契约不够用：先停，在群里发"需要新增 X（门面方法/接口/字段），原因是 Y"，等 PM 回复后再动 `common`。

### 12.4 最小验证命令（每人交付前必跑，写进提交说明）

```bash
# 后端（在 backend/SmartReplenishmentBackend；Windows CMD 用 mvnw.cmd / mvn）
./mvnw -q -DskipTests compile     # 有单测时：./mvnw test
# 算法（在 FastAPIProject；先激活 .venv：Windows 用 .venv\Scripts\activate）
python -m pytest -q               # 或 uvicorn app.main:app --port 8500 后 curl /algo/health
# 前端（在 front/SmartReplenishmentFront）
npm run type-check && npm run build
# 接口冒烟（示例，具体按模块；Windows PowerShell 用 curl.exe）
curl -s -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d '{"username":"manager","password":"123456"}'
curl -s "http://localhost:8080/api/v1/replenishment/suggestions?storeId=1&sugDate=2026-12-29" -H "Authorization: Bearer <TOKEN>"
curl -s http://localhost:8500/algo/health
```

### 12.5 AI 辅助记录（报告附录 C 用，每人自己留一份）

每次让 AI 做完一个任务，记一行：`日期 | 任务 | AI 给的关键建议 | 采纳/驳回 | 理由（若驳回，改成什么）`。阶段三报告中已经写过评审记录，编码阶段继续累加（≥3 条/人），期末报告用。

---

## 13. 协作流程：分支、提交、验收

### 13.1 分支模型（仓库 `origin/main`；已有分支 `catering-lxh` 不再使用）

| 分支 | 谁用 | 规则 |
|---|---|---|
| `main` | 全组 | 始终可编译可启动；只接受自测通过 + 另一位成员看过 diff 的合并 |
| `feat/f1-master`、`feat/f2-replenishment`、`feat/f3-orders`、`feat/f4-inventory`、`feat/f5-alerts`、`feat/f6-dashboard` | 各成员 | 每人一条长期功能分支，只改自己模块；每天开工先 `git pull --rebase origin main`（已有 `catering-lxh` 为早期试验分支，不作为长期分支） |
| `fix/<模块>-<问题>` | 谁修谁开 | 短期分支，修完删 |

- 提交/推送：`git add` 只加自己的文件（用 `git status` 检查一遍，别把 `.idea/`、`target/`、`node_modules/`、`dist/`、`__pycache__/`、`.env`、`*.log` 带进去）；`git diff --cached --stat` 确认；`git commit -m "feat(F2): 每日补货建议生成与落库"`；`git push origin feat/f2-replenishment`；合并前在群里 @PM 或用 GitHub PR（标题同 commit 规范），由 PM/另一位成员看 diff 后 squash 合并到 `main`。
- 合并前必须：`./mvnw compile`（后端改）/ `pytest`（算法改）/ `npm run type-check && npm run build`（前端改）通过，并在 PR 写明"怎么测的"。
- 禁止：`git push -f` 到 `main`；`git reset --hard` 后强推到共享分支；把别人分支的提交 cherry-pick 进 main 当自己的；在 `main` 上直接开发。

### 13.2 Commit message（统一格式）

`<type>(<scope>): <中文简述，≤50 字>`；`type ∈ feat|fix|refactor|docs|test|chore|sql|style`；`scope ∈ f1..f6|common|algo|web|db|docs|bootstrap`。例：

- `feat(F1): 登录接口与 JWT 过滤器接入`
- `sql(F2): rp_ 五表建表与种子数据`
- `fix(F3): 审批重复提交返回 409`
- `chore(bootstrap): 统一包名 com.canting 与依赖基线`
- `docs(readme): 补充启动步骤与种子账号`

一次提交只做一件事；不提交生成物/IDE 配置/二进制文件（图片仅限 logo、界面截图且 ≤500KB）。

### 13.3 每日节奏（建议）

- 早上：`git pull --rebase origin main` → 看 §14 与群里"口径变更"消息；
- 白天：按 §3 的用例清单推进，接口先通再页面；每次只让 AI 做一件小而完整的事；
- 晚上：自测（§12.4）+ 提交 + 在群里报"完成 / 卡住 / 明天做"一句话；PM 把新登记的接口/表/口径改动更新回本文件（版本号 +0.1，写变更记录）。

### 13.4 模块完成定义（DoD，缺一不算完成）

- [ ] 自己前缀的 `sql/fX_schema.sql`、`fX_seed.sql` 在 MySQL 8 可重复执行；表/索引/约束与本指南 §8 一致；
- [ ] 自己模块的 Java 代码按 §6 落位，命名符合 §7；`./mvnw test` 通过（至少覆盖关键 Service 方法：正常 + 校验失败 + 冲突）；
- [ ] 若负责算法：`FastAPIProject/app/routers/fX_*.py` 实现且 `pytest` 通过（含报告算例数值断言），`/docs` 可看到接口；
- [ ] 自己模块的对外 REST 全部登记在 §9.5 表且 Swagger 可访问；返回 Result 信封与错误码符合 §9；权限与门店范围校验已做；
- [ ] 若提供门面：`XxxQueryApiImpl` 在 `api/` 包、`@Service`，`common/api` 签名与 §9.4 一致；
- [ ] 前端页面可打开、数据真实来自接口（无 mock 兜底留在默认路径）、空/错/加载态齐全、控制台无报错；
- [ ] 提交说明写清"怎么测的"；AI 采纳/驳回记录已追加。

---

## 14. 常见冲突与裁决口径

| 场景 | 统一裁决（照此，不要再问） |
|---|---|
| 前端想直接调 FastAPI（快、省掉一层） | 不允许。只能调 Spring Boot `/api/v1/**`，由 Spring 调 FastAPI。 |
| FastAPI 想读 MySQL 取历史销量 | 不允许。请求体里已带 `history`，FastAPI 只算不算库。 |
| F6 看板想直接 `JOIN` 订单表/库存表 | 不允许。用 `OrderQueryApi.summary / InventoryQueryApi.lossCost / AlertQueryApi.shortageFacts / ReplenishmentQueryApi.suggestion` 等门面取数，在 Java 聚合。 |
| F3 审批需要 F2 的建议明细 | 用 `ReplenishmentQueryApi.suggestion(storeId, sugDate)`；不要直接读 `rp_` 表。 |
| F4 收货想直接改 `od_order_line` | 不允许。调 `OrderQueryApi.applyReceiptResult(cmd)`（F3 实现，按 receiptNo 幂等）。 |
| F2 想在 Spring 里自己算预测（不调 FastAPI） | 不允许，算法只在 FastAPI；Spring 只保留契约规定的降级（WMA + z=1.65）。 |
| 算法超时了怎么办 | F2 降级并标 `algoDegraded=true`；F4 降级按 FEFO 排序；F5 本轮跳过不建不关；手动重算不可降级 → 503。 |
| 建议"同一日只有一版"还是"多版本" | 多版本：`version_no` 递增；只有一条 `PUBLISHED`，旧版 `SUPERSEDED`；读取只取 `PUBLISHED`（阶段三稿里的"仅一版"以 F2 4.3.2 DDL 为准）。 |
| 生效日期早于今天，返回 400 还是 422？ | 422 + code 42200（业务规则）。F2 稿示例里写 400 的地方按本指南。 |
| 角色/用户名在 F1 种子怎么写 | 按 §2.1 与 §2.4，一字不改；F1 提供 `CurrentUser` 与 `/api/v1/auth/**`。 |
| 状态枚举用大写还是小写 | 大写英文（`SCHEDULED`、`PENDING_APPROVAL`、`HANDLED`…），前后端一致。 |
| 预警"处理/忽略"后的状态 | `HANDLED` / `IGNORED`；`TRANSFER` 仍为 `OPEN` 只换处理人；`active_mark` 只对 OPEN 生效。 |
| 主子表删除 | 本系统不做物理删除：主数据用 `status` 停用；单据用状态（`CANCELLED/VOID`）；账本/记录只追加。 |
| 前端要用图表库吗 | 用 ECharts（PM 已装），统一 `BaseChart.vue` 封装，不引别的图表库。 |
| 时间显示 | 后端返回 ISO-8601（+08:00）或 `yyyy-MM-dd`；前端 `format.ts` 统一格式（`MM-DD HH:mm` / `yyyy-MM-dd`），不要各自写 `new Date().toLocaleString()`。 |
| AI 给的代码和指南冲突怎么办 | 改 AI 的输出，不改指南；若指南确实错 → 停下报 PM。 |
| 想加一个"顺手"的字段/接口 | 先登记（群里说 + PM 更新本文件 §9.5 / §8.2），再写代码；不登记的新增一律不合。 |

---

## 附录 A：Day 0 基线对齐清单

> 状态：**2026-12-30 已完成（孟远在本机执行；后端部分由罗彬复核）**；一次提交 `chore(bootstrap): 对齐编码基线`，commit `________`（提交后回填）。
> 实测环境：后端 WSL Maven 3.8.7 + JDK 17；前端 Windows Node v22.13（IDEA 自带，低于依赖要求，`npm install` 有 EBADENGINE 警告，但 type-check/build 通过——**建议把 Node 升到 ≥22.22 或 24 LTS**）/ npm 10.9（npmmirror）；Python venv（`FastAPIProject/.venv`，Py3.14 仅本机测试用，不入库）；MySQL `127.0.0.1:3306`，`root/123456`。
> 实测结果：`mvn compile` ✅ · `mvn test` ✅ · `pytest` ✅ · `npm run type-check` ✅ · `npm run build` ✅ · `init.sh` 连跑两次 ✅ · `/swagger-ui/index.html` 200 ✅ · 未登录访问 `/api/v1/**` → 401 + Result 信封 ✅ · `/login` 与主壳页面截图 ✅
> **下面没打勾的项 = 还没做，别当成已完成**。后续若改基线，在本节末尾追加日期、改动、commit。

### A.1 后端（罗彬执行）

- [x] `pom.xml`：`<parent>` 版本 `4.2.1` → **`3.2.12`**；`<groupId>org.example</groupId>` → **`com.canting`**；`<artifactId>` 改为 `smart-replenishment-backend`；`<name>` 改 `SmartReplenishmentBackend`；保留 `java.version=17`、mysql-connector-j、lombok、spring-boot-starter-test。
- [x] 增加依赖（父 POM 管版本的不用写 version；**实际已按此写完并编译通过**）：
  - `spring-boot-starter-web`、`spring-boot-starter-validation`、`spring-boot-starter-security`、`spring-boot-starter-jdbc`（保留）
  - `com.baomidou:mybatis-plus-spring-boot3-starter:3.5.19` + `com.baomidou:mybatis-plus-jsqlparser:3.5.19`（分页插件必需）
  - `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0`
  - `io.jsonwebtoken:jjwt-api:0.12.6`、`jjwt-impl:0.12.6`（runtime）、`jjwt-jackson:0.12.6`（runtime）
- [x] 包重命名：删除 `src/main/java/org/example/smartreplenishmentbackend/`，新建 `src/main/java/com/canting/CantingApplication.java`（类名 `CantingApplication`，加 `@MapperScan("com.canting.module.**.mapper")`）；单测 `src/test/java/com/canting/CantingApplicationTests.java`；删除 `target/`。
- [x] `application.yml` 重写为：

```yaml
server:
  port: 8080
spring:
  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/canting?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:123456}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jackson:
    time-zone: Asia/Shanghai
    default-property-inclusion: always
    generator:
      write-bigdecimal-as-plain: true
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 12MB
mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
logging:
  level:
    com.canting: info
app:
  algo:
    base-url: ${ALGO_BASE_URL:http://localhost:8500}
    token: ${ALGO_TOKEN:dev-algo-token}
  jwt:
    secret: ${JWT_SECRET:dev-only-secret-change-me-0123456789abcdef}
    expire-hours: 12
```

- [x] 建 `com.canting.common` 骨架（**已实现，非空壳**）：`web/{Result,PageResult,PageQuery}`、`exception/{ErrorCode,BizException,GlobalExceptionHandler}`、`security/{CurrentUser,CurrentUserHolder,JwtService,JwtAuthenticationFilter}`、`config/{SecurityConfig,MybatisPlusConfig,OpenApiConfig,RestClientConfig}`、`enums/RoleCode`。
- [x] 根 `.gitignore` 补：`.idea/`、`*.iml`、`.env`、`*.log`、`node_modules/`、`target/`、`dist/`、`__pycache__/`、`.venv/`、`.pytest_cache/`；`git rm -r --cached` 把已提交的 `.idea` 去掉（`FastAPIProject/.idea`、`backend/.../.idea` 等）。

### A.2 FastAPI（孟远执行）

- [x] 新建 `FastAPIProject/app/{__init__.py, main.py}`、`app/core/{__init__.py, security.py}`、`app/routers/{__init__.py, f2_replenishment.py, f4_fefo.py, f5_alert.py}`（三个路由为 **Day 0 占位骨架**：只有 `APIRouter` + `Depends(verify_token)`，由 F2/F4/F5 各自填实现）、`tests/{__init__.py, test_health.py}`、`pytest.ini`；已删除根目录 `main.py`、`test_main.http`；`main.py`：`FastAPI(title="Smart-Replenishment Algo", version="1.0.0")` + `include_router` + `GET /algo/health`。
- [x] `FastAPIProject/requirements.txt`：`fastapi>=0.115`、`uvicorn[standard]>=0.30`、`pydantic>=2.7`、`numpy>=1.26`、`pytest>=8`、`httpx>=0.27`。
- [x] `FastAPIProject/.gitignore`：`__pycache__/`、`.venv/`、`.pytest_cache/`、`.idea/`、`test_main.http` 保留无妨。
- [x] `app/core/security.py`：`verify_token(x_algo_token: str = Header(...))` 用 `secrets.compare_digest` 比对 `ALGO_TOKEN` 环境变量（默认 `dev-algo-token`），不等抛 401；`/algo/health` 不挂依赖。

### A.3 前端（孟远执行）

- [x] `vite.config.ts` 加：`server: { port: 5173, proxy: { '/api': { target: 'http://localhost:8080', changeOrigin: true } } }`；可移除 `vueDevTools()`（保留也行）。
- [x] 已装：element-plus 2.14.10、@element-plus/icons-vue 2.3.2、axios 1.23.0、echarts 6.1.0（Windows npm，npmmirror）。
- [x] `src/main.ts`：`import ElementPlus from 'element-plus'; import 'element-plus/dist/index.css'; import zhCn from 'element-plus/es/locale/lang/zh-cn'; app.use(ElementPlus, { locale: zhCn })`；引入 `@/assets/styles/tokens.css`、`main.css`。
- [x] 删除脚手架演示文件：`src/components/HelloWorld.vue、TheWelcome.vue、WelcomeItem.vue、icons/*`、`src/views/HomeView.vue、AboutView.vue`、`src/stores/counter.ts`、`src/assets/logo.svg`、`base.css`（`main.css` 重写）、`components/__tests__/HelloWorld.spec.ts`。
- [x] 新建（**均已实际实现**）：`assets/styles/{tokens.css, main.css}`、`assets/logo.svg`（墨绿麦穗）、`layouts/MainLayout.vue`、`components/{AppSidebar,AppTopbar,PageHeader,StatCard,StatusTag,BaseChart}.vue`、`router/index.ts` + `router/modules/{master,replenishment,orders,inventory,alerts,dashboard}.ts`（空骨架，各模块登记路由）、`api/{request.ts, auth.ts}`、`stores/{auth.ts, app.ts}`、`types/{common.ts, auth.ts}`、`utils/{format.ts, download.ts}`、`views/login/LoginView.vue`（登录页 UI，接 `/api/v1/auth/login`）、`views/placeholder/NotReadyView.vue`（未登记路由占位：显示"页面建设中"）；`App.vue` 只留 `<RouterView />`。
- [x] `index.html`：`<title>青禾餐饮 · 智能补货</title>`、`lang="zh-CN"`。

### A.4 数据库与脚本（各模块 + PM）

- [x] `sql/` 已建 12 个占位文件（`f1_schema.sql` … `f6_seed.sql`，头注释 `-- F# <前缀> 表：负责人`）；当前只有注释，各模块当天填充自己的。
- [ ] **F1 先给出 `f1_schema.sql / f1_seed.sql` 的真实内容**（含 §2.4 账号、2 门店、6 SKU、区域、在售清单、3 天销售快照、日历示例）——属 F1 编码任务，待罗彬填写。
- [x] `scripts/db/init.sh`（PM）：`set -e`；`mysql -uroot -p"$DB_PASSWORD" -e "CREATE DATABASE IF NOT EXISTS canting DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"`；`USE canting`；按 f1…f6 顺序 `source` schema 再 seed；支持重复执行。
- [x] 根 `README.md`（PM）：项目一句话、目录、端口、环境变量、启动步骤（DB → FastAPI → Spring → 前端）、种子账号表（§2.4）、常见问题。

### A.5 验收记录（2026-12-30，孟远本机实测）

- [x] 后端：`./mvnw -q -DskipTests compile` ✅、`./mvnw test` ✅（1 test passed；Spring Boot 3.2.12 启动、MyBatis-Plus 3.5.19 注册成功）
- [x] 算法：`python -m pytest -q` ✅（1 passed：`/algo/health` 返回 `{"status":"ok","version":"1.0.0"}`）；`uvicorn app.main:app --port 8500` 起动后 `/docs` 200、`/algo/health` 同值
- [x] 前端：`npm run type-check` ✅、`npm run build` ✅（Vite 8.4.6）；headless Chrome 截图：`/login` 登录页与带登录态的主壳（侧栏+顶栏+占位页）正常，console 无报错
- [x] `bash scripts/db/init.sh` 连跑两次 ✅（库 `canting` 已建；12 个占位 SQL 均可执行——**表要等各模块填 `fX_schema.sql` 后才有**）
- [x] 后端：`/swagger-ui/index.html` 200、`/v3/api-docs` 200、分组文档 `/v3/api-docs/f2-replenishment` 200；未登录访问 `/api/v1/replenishment/suggestions` → HTTP 401 `{"code":40100,"message":"未登录或令牌无效","data":null,"timestamp":"2026-12-30T12:11:19+08:00"}`
- [ ] **全组（6 人）**：各自 `git pull` 后在各自电脑按上面命令复跑一遍并回群里确认（本机已验证；他人机器还没跑）

## 附录 B：与阶段三稿（v2.0）的差异及报告修订点

> 组会后请 PM 按此表把阶段三 4.1 / 4.2 / 4.3 里对应文字改掉（或在本指南再版时统一），避免报告与代码"两套口径"。

| # | 阶段三稿（v2.0） | 编码基线（v2.1，本指南） | 说明 |
|---|---|---|---|
| 1 | Spring Boot **3.2.x** | **3.2.12** | 细化版本；脚手架 4.2.1 在 Day 0 改回 3.2.12 |
| 2 | springdoc **2.5.x** / MyBatis-Plus **3.5.x** / jjwt **0.12.x** | **2.5.0** / **3.5.19**（starter 后缀 `spring-boot3`） / **0.12.6** | 锁定版本 |
| 3 | Vue **3.4** / Vite **5** / Node **18+** | **Vue 3.5 / Vite 8 / TS 6 / Node ≥ 22.22（推荐 24 LTS）**（脚手架额外装了依赖的实际要求）；另装 Element Plus 2.x、axios 1.x、echarts 6.x（已装 6.1.0） | 以 `front/…/package.json` 为准；报告中写"Vue 3.x / Vite 8" |
| 4 | 仓库目录 `backend/pom.xml`、`algo-service/`、`frontend/` | 实际：`backend/SmartReplenishmentBackend/`、`FastAPIProject/`（内含 `app/`）、`front/SmartReplenishmentFront/` | 报告 4.1.6 目录树与 4.1.7 启动命令按 §6.1 / §5.3 更新 |
| 5 | 包根 `com.canting`（设计稿） vs 脚手架 `org.example.smartreplenishmentbackend` | **统一 `com.canting`**，启动类 `CantingApplication` | 附录 A.1 一次改完 |
| 6 | 库名 `canting`（设计稿） vs 脚手架 `replenishment` | **`canting`** | Day 0 改 `application.yml` |
| 7 | 4.1.3 写"F2 只读 F1、F4" | **F2 上游 = F1、F3（在途 inTransit）、F4** | 与 4.1.8 门面表（OrderQueryApi.inTransit 调用方含 F2）及 F2 取数一致 |
| 8 | F2 提示词："同一 store+sugDate+SCHEDULED 只保留一版"；阶段三 F2 稿改为多版本 | **多版本**：`version_no`；唯一键 4 列；仅 1 条 `PUBLISHED`，旧版 `SUPERSEDED` | 以《阶段三_F2…》4.3.2 DDL 为准 |
| 9 | F2 稿："生效日期早于今天 → 400" | **422（code 42200）** 业务规则 | 按 §9.2 错误码表 |
| 10 | 报告未定义错误码、DTO 后缀、业务单号格式、分支/提交规范、权限矩阵、种子用户名 | 见本指南 §9.2、§7.2、§7.4、§13、§2.3、§2.4 | 编码阶段新增统一标准；报告中"系统设计"若要写，以本指南为准 |
| 11 | `al_alert.status`、处理动作未列全 | `status ∈ OPEN/HANDLED/IGNORED`；`action ∈ HANDLE/IGNORE/TRANSFER` | §3.6 |
| 12 | F4 的 9 张表名（iv_receipt 等）在提示词里只给了部分 | §8.2 表清单为准 | 以本表为准写 `sql/f4_schema.sql` |

---

## 附录 C：术语表

| 术语 | 统一含义 / 英文/字段 |
|---|---|
| SKU | 最小库存管理单位（本系统 = 单一原料 × 规格）；`skuId` |
| 箱规 | 一箱/一袋/一桶包含的基本单位数量；`cartonQty` |
| MOQ | 最小起订量；`moq` |
| 提前期 L | 从下单到到货可用的天数；`leadTimeDays` |
| 服务水平 | 不缺货的目标概率，0–1 小数；`serviceLevel`（z = Φ⁻¹(服务水平)） |
| 安全库存 SS | `⌈z·σ·√L⌉`；`safetyStock` |
| 目标库存 S | `⌈y·L + SS⌉`；`targetStock` |
| 净需求 QD | `max(0, S − 可用库存 − 在途)`；`netDemand` |
| 建议量 Q | 按箱规向上取整且 ≥ MOQ 的订货建议；`suggestQty` / 行 `suggestedQty` |
| 建议区间 | 用预测上下限复算的 `[suggestMin, suggestMax]` |
| 置信度 | 高（有效周数 ≥8）/ 中（4–7）/ 低（<4，冷启动）；`confidence` |
| 冷启动 | 有效数据不足 4 周时用同店型同品类日均 × 0.9 估预测 |
| 可用库存 | 现有库存 − 预留/冻结；`InventoryQueryApi.availability` |
| 在途 | 已提交/已批准但未完成收货的数量；`OrderQueryApi.inTransit` |
| 四因素解释 | 预测需求、安全库存、现有库存、在途量 → 净需求 → 建议量 |
| FEFO | 先到期先出；五条规则见 §4.7 |
| 四数量 | 建议量、确认量、批准量、实收量（`suggestedQty/orderQty/approvedQty/receivedQty`） |
| 采纳率 | 未调整建议条数 ÷ 建议总条数 |
| MAPE / Bias | 预测误差指标：`mean(abs(actual−pred)/actual)`（actual>0）/ `Σ(pred−actual)/Σactual` |
| 硬降级 | 算法服务不可用时的 Java 兜底（规则见 §5.5）并标记 `algoDegraded` / `f3_sync_status` |
| 门面（Facade） | `com.canting.common.api` 里的 `*QueryApi`，跨模块只读访问的唯一方式 |

---

## 文档修订记录

| 版本 | 日期 | 改了什么 | 影响谁 |
|---|---|---|---|
| v1.0 | 2026-12-30 | 初稿（编码基线 v2.1）：§0–§14 + 附录 A/B/C | — |
| v1.1 | 2026-12-30 | 入仓版：加 §0.0「60 秒清单」与 §0.4「最小必读集」；§12.0「AI 先读什么」；路径改为仓库内；启动/验证命令改用 Maven Wrapper 与 Git Bash 说明；F2 DDL 口径统一为「以 `sql/f2_schema.sql` 为准」；附录 A 改为执行记录；新增根目录 `AGENTS.md`、`README.md`、`.gitattributes`、PR 模板 | 全组 |
| v1.2 | 2026-12-30 | Day 0 已执行：附录 A 打勾 + A.5 实测记录；补 `mybatis-plus-jsqlparser` 依赖；echarts 6.1.0；§6.1 目录树按实创建（config 4 类、占位页 NotReadyView、pytest.ini/test_health.py）；common 安全骨架已实现 | 全组 |
| v1.3 | 2026-12-31 | §0.2 改为「通用模板 + 六人专属提示词（整段复制）」，成员只用改「本轮任务」；§0.2.1 替换表并入各人提示词 | 全组 |
| v1.4 | 2026-12-31 | F1 最小集落地：§8.2 冻结 F1 13 表与补充约定（md_store.region_id 等）；§9.3 regionIds 为字符串数组与 storeIds 口径；§9.4 `users(role,status)` + common.dto 字段定稿表；§9.5 F1 只读接口实现清单 | 全组 |
| v1.5 | 2026-12-31 | F2 全模块落地：§4.5 补算法实现细则；§8.2 冻结 F2 5 表（解释快照列、mape/bias DECIMAL(8,4) 比例）与 F1 56 天销售历史；§9.4 补 F2 门面 DTO + 新建 Inventory/Order/Alert 门面接口与 DTO（待 F4/F3/F5 实现）；§9.5 F2 六接口实现说明；§9.6 算法出参补充与 Date 序列化坑 | 全组 |

*每次口径变更由 PM 更新并在群里通知：版本号 +0.1，写清"改了什么 / 影响谁"。发现冲突不要自己改，在群里按"条款号 → 现状 → 建议"报给 PM。*
