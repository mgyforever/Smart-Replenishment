# 鲜链智补 · 连锁餐饮门店订货与库存智能补货系统

> 面向连锁餐饮总部、区域督导和门店店长的补货决策协同平台。  
> 从近 7 日销量与当前库存出发，给出**可解释、可追溯、可调整**的补货建议，并将店长调整、超区间复核与最终确认量完整留痕。

本项目是一套可直接运行的前后端分离全栈基础工程：**Vue 3 + Element Plus + Axios** 负责交互界面，**纯 Java Spring Boot** 负责 REST API、权限与业务规则，**MySQL + MyBatis-Plus** 负责持久化。系统内置可重复初始化的演示数据和三档角色账号，适合课程实训、方案演示和二次开发。

![运营总览](docs/screenshots/02-dashboard.png)

## 功能范围

| 模块 | 已实现能力 |
| --- | --- |
| 身份认证与权限 | 账号密码登录、BCrypt 校验、JWT 签发与校验、`/auth/me` 会话恢复、角色路由守卫、接口级 `@PreAuthorize`、退出登录、403 无权限页面、404 页面 |
| 运营总览 | 总部/区域视角的门店进度与汇总 KPI；店长按所属门店和个人工单统计；建议金额、已确认金额、待审批数、低库存项、品类金额分布、低库存清单 |
| 补货建议 | 按日期、门店、食材关键词和状态筛选；分页列表；查看计算依据快照、采购条款、调整审计记录；管理员按日生成建议；当日重复生成幂等 |
| 店长调整 | 店长仅可调整本店、可编辑状态的建议；填写数量与原因（5–200 字）；建议区间内自动确认并回写最终确认量；超出区间进入待审批且不改最终量 |
| 审批中心 | 管理员、区域督导查看待审批/已通过/已驳回/自动通过记录；抽屉内对照计算依据审批；复核意见批准时可选、驳回时必填；不能审批本人发起的调整；状态与历史实时回写 |
| 门店管理 | 门店分页、搜索、区域/状态筛选；新增与编辑；编码转大写且全局唯一；停用门店保留历史但不再生成新建议；新增门店可被店长账号绑定 |
| 食材档案 | 食材分类、单位、保质期、储存方式和说明维护；供应商、箱规、起订箱数、采购提前期和参考单价维护；搜索、筛选、启停校验；箱规/起订箱数/单价/提前期后端强校验 |
| 工程能力 | 统一 `ApiResponse` 响应、参数校验、全局异常处理、跨域配置、MyBatis-Plus 分页、规则引擎单元测试、库表约束、种子脚本、接口文档和验收记录 |

> 当前版本的销量与库存由种子脚本提供，页面不包含销量/库存录入；供应商为只读基础档案。建议算法是**可解释的规则基线**，不是机器学习模型，这也符合“把经验沉淀成可解释、可追溯的补货决策”的项目定位。

### 界面预览

| 登录 | 门店补货建议与解释抽屉 |
| --- | --- |
| ![登录页](docs/screenshots/01-login.png) | ![门店补货建议](docs/screenshots/03-store-suggestions.png) |

| 总部审批抽屉 | 审批通过后回写 |
| --- | --- |
| ![审批抽屉](docs/screenshots/04-review-drawer.png) | ![审批完成](docs/screenshots/05-approved.png) |

| 门店档案 | 食材档案 |
| --- | --- |
| ![门店管理](docs/screenshots/06-stores.png) | ![食材档案](docs/screenshots/07-ingredients.png) |

更多界面（含 403 权限拦截页）见 [docs/screenshots](docs/screenshots)。

## 技术栈

| 层次 | 技术 | 版本/说明 |
| --- | --- | --- |
| 前端框架 | Vue | 3.5.x，`<script setup>` 组合式 API |
| UI 组件 | Element Plus + `@element-plus/icons-vue` | 2.14.x |
| 状态与路由 | Pinia、Vue Router | Pinia 4.x、Vue Router 5.x（history 路由） |
| HTTP 客户端 | Axios | 1.23.x，请求/响应拦截器统一注入 JWT、处理业务错误与 401 |
| 构建工具 | Vite | 8.x，开发代理 `/api` 至 `http://localhost:8080` |
| 后端框架 | Spring Boot | 4.2.1，纯 Java（不使用 Kotlin） |
| 语言与构建 | Java、Maven Wrapper | Java 21 编译目标；JDK 26 实测运行 |
| 持久层 | MyBatis-Plus | 3.5.19，`mybatis-plus-spring-boot4-starter` + 分页插件 |
| 数据库 | MySQL | 8.0+，utf8mb4，完整外键、唯一键与 CHECK 约束 |
| 安全 | Spring Security + JOSE | 自定义 JWT 过滤器链；BCrypt 密码哈希；JWT HS256 |
| 校验与日志 | Jakarta Validation、SLF4J | DTO 校验、统一异常；服务端方法级权限 |

后端 `pom.xml` 使用 `spring-boot-starter-webmvc`、`spring-boot-starter-security` 与 `spring-security-oauth2-jose`，**只使用 JOSE 的 JWT 能力**，不启用默认资源服务器过滤器链；`SecurityConfig` 注册自定义过滤器与 401/403 JSON 处理。

## 系统架构

```text
┌──────────────────────────────┐        ┌────────────────────────────────────┐
│  Vue 3 SPA (5173)            │  HTTP  │  Spring Boot 4.2 (8080)            │
│  Element Plus / Pinia        │ ──────▶│  Controller → Service → Mapper     │
│  Axios: /api → Vite Proxy    │  JSON  │  Spring Security + JWT 过滤器       │
└──────────────────────────────┘        │  Jakarta Validation / 全局异常       │
                                        │  MyBatis-Plus / 计算基线             │
                                        └──────────────┬─────────────────────┘
                                                       │ JDBC
                                        ┌──────────────▼─────────────────────┐
                                        │  MySQL 8.x                         │
                                        │  chainfresh_replenish              │
                                        └────────────────────────────────────┘
```

目录结构：

```text
.
├─ backend/                      # Spring Boot 后端
│  ├─ src/main/java/com/chainfresh/replenish/
│  │  ├─ auth/                   # 登录与会话
│  │  ├─ security/               # JWT、权限过滤器、用户上下文
│  │  ├─ store/ ingredient/ supplier/   # 基础档案
│  │  ├─ inventory/ sales/       # 库存与销量
│  │  ├─ suggestion/             # 建议生成、计算器、调整与复核
│  │  ├─ dashboard/              # 运营总览聚合
│  │  └─ common/                 # 响应、异常、分页
│  ├─ src/main/resources/application.yml
│  ├─ src/test/                  # JUnit 规则与接口测试
│  ├─ pom.xml
│  └─ mvnw / mvnw.cmd
├─ frontend/                     # Vue 3 前端
│  ├─ src/api/                   # Axios 实例与模块 API
│  ├─ src/stores/auth.js         # 登录态与角色
│  ├─ src/router/index.js        # 路由与角色守卫
│  ├─ src/layouts/MainLayout.vue # 侧边栏、顶栏、响应式布局
│  ├─ src/views/                 # 登录、总览、建议、审批、门店、食材、403/404
│  ├─ src/styles/                # 设计令牌、组件覆盖与响应式样式
│  └─ vite.config.js
├─ database/
│  ├─ schema.sql                 # DDL，重建全部业务表
│  └─ seed.sql                   # 可重复执行演示数据
├─ docs/
│  ├─ 架构与接口说明.md
│  ├─ 验收记录.md
│  └─ screenshots/
├─ .gitignore
└─ README.md
```

## 快速开始

### 1. 环境准备

- JDK 21 及以上（项目以 Java 21 编译，实测 JDK 26）
- Node.js 20.19+ 或 22.12+（Vite 8 要求），npm 10+
- MySQL 8.0+（需支持 `utf8mb4_0900_ai_ci` 与 CHECK 约束）
- 无需单独安装 Maven，项目自带 Maven Wrapper

### 2. 初始化数据库

> ⚠️ `schema.sql` 会 **DROP 并重建业务表**，仅用于开发/演示数据库，切勿直接指向生产环境。

在项目根目录执行（会提示输入 MySQL 密码）：

```bash
mysql -u root -p --default-character-set=utf8mb4 -e "source database/schema.sql"
mysql -u root -p --default-character-set=utf8mb4 -e "source database/seed.sql"
```

也可以使用数据库客户端依次执行 [database/schema.sql](database/schema.sql) 和 [database/seed.sql](database/seed.sql)。脚本默认数据库名为 `chainfresh_replenish`。

初始化后应得到：5 家门店、4 家供应商、12 种食材、4 个演示账号、60 条库存快照、近 14 天销量，以及生成建议所需的采购条款。`seed.sql` 使用自然主键和 `INSERT ... ON DUPLICATE KEY UPDATE`，重复执行不会产生重复数据。

### 3. 启动后端（8080）

默认连接 `localhost:3306`、数据库 `chainfresh_replenish`、用户 `root`、空密码。不同环境请先设置环境变量：

```powershell
# PowerShell 示例
$env:DB_HOST = "127.0.0.1"
$env:DB_PORT = "3306"
$env:DB_NAME = "chainfresh_replenish"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的MySQL密码"
$env:APP_JWT_SECRET = "请替换为长度不少于32字节的随机密钥"
```

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

```bash
# macOS / Linux
cd backend
export DB_USERNAME=root DB_PASSWORD='你的MySQL密码'
export APP_JWT_SECRET='请替换为长度不少于32字节的随机密钥'
./mvnw spring-boot:run
```

健康检查：

```bash
curl http://localhost:8080/api/health
```

首次启动且当天无建议时，`app.demo.auto-generate-suggestions=true` 会自动生成当日建议；管理员也可在“补货建议”页点击“生成今日建议”，或调用 `POST /api/replenishment/suggestions/generate`（同一天重复调用不会重复插入）。

### 4. 启动前端（5173）

```powershell
cd frontend
npm install
npm run dev
```

浏览器访问 <http://localhost:5173>。开发服务器通过 Vite 代理把 `/api` 转发到 `http://localhost:8080`；如需修改后端地址，可复制 `frontend/.env.example` 为 `.env.local` 并设置 `VITE_PROXY_TARGET`。如前端直接跨域访问后端，可设置 `VITE_API_BASE_URL=http://localhost:8080/api`（后端默认允许 `localhost:5173` 与 `127.0.0.1:5173` 的 CORS）。

生产构建：

```bash
cd frontend
npm run build
npm run preview      # 预览构建产物，默认 4173 端口
```

构建产物位于 `frontend/dist/`，可交给 Nginx 等静态服务器托管，并把 `/api` 反向代理到后端。后端可用 `.\mvnw.cmd clean package` 后执行 `java -jar target\replenish-backend-0.1.0-SNAPSHOT.jar`。

## 演示账号

种子数据内置以下账号，登录页的角色卡片可一键填入前三个账号：

| 角色 | 账号 | 密码 | 数据范围与主要权限 |
| --- | --- | --- | --- |
| 总部管理员 `ADMIN` | `admin` | `Admin@123` | 全部门店与建议、审批、生成建议、门店与食材新增/编辑 |
| 区域督导 `SUPERVISOR` | `supervisor` | `Supervisor@123` | 总部视角只读档案与建议；审批超区间调整 |
| 门店店长 `MANAGER` | `manager1` | `Manager@123` | 张伟，上海静安旗舰店；仅本店建议与本人调整；不能进入审批中心 |
| 门店店长 `MANAGER` | `manager2` | `Manager@123` | 陈晨，苏州园区店；仅本店建议与本人调整 |

> 以上账号、密码、JWT 默认密钥仅用于本地演示。部署到任何共享或公网环境前，必须替换 `APP_JWT_SECRET`、修改演示密码并收敛数据库权限。

## 补货计算规则与状态流转

计算器位于 `backend/src/main/java/com/chainfresh/replenish/suggestion/ReplenishmentCalculator.java`，每次生成会把计算输入与结果作为快照写入 `suggestion`，因此后续主数据变化不会改写历史解释。

### 计算基线

1. 取建议日前 7 个自然日的销量，按时间从早到晚赋予权重 `1..7`，缺失日期记为 `0` 但仍占权重；加权日均：
   `averageDaily = Σ(当日销量 × 权重) / 28`
2. 预测需求：`forecast = averageDaily × (leadTimeDays + 1)`
3. 目标库存：`target = forecast + safetyStock`
4. 净需求：`netRequirement = max(0, target - onHandQty - inTransitQty)`
5. 三档区间分别对预测与安全库存施加系数：

| 档位 | 预测系数 | 安全库存系数 | 含义 |
| --- | --- | --- | --- |
| 下限 `lowerQty` | 0.90 | 0.50 | 保守保底 |
| 建议 `recommendedQty` | 1.00 | 1.00 | 规则基线净需求 |
| 上限 `upperQty` | 1.10 | 1.50 | 需求偏高缓冲 |

6. 每一档先按 `raw = forecast × 预测系数 + safetyStock × 安全系数 - 现有库存 - 在途` 计算原始量；`raw ≤ 0` 取 0，否则向上取整到整箱并满足最小起订箱数：`ceil(raw / boxSpec)` 与 `moqBoxes` 取较大值，再乘以 `boxSpec`。
7. 置信度只表达销量数据完整度：有效数据 7 天为 `HIGH`、4–6 天为 `MEDIUM`、≤3 天为 `LOW`。

### 建议与审批状态

```text
建议 suggestion.status:
  OPEN(待确认/可调整) ──店长调整且在区间内──▶ APPROVED(区间内自动确认)
  OPEN ──店长调整且超出区间──▶ PENDING_APPROVAL(待审批) ──管理员/督导批准──▶ APPROVED
                                                        └────────驳回────────▶ REJECTED
  REJECTED(已驳回，可重新调整) ──店长重新提交──▶ 按区间规则进入 APPROVED 或 PENDING_APPROVAL
```

- **区间内调整**：`lowerQty ≤ afterQty ≤ upperQty`，立即通过，新增 `adjustment` 状态为 `AUTO_APPROVED`，建议 `finalQty = afterQty`、`adjustedQty = afterQty`。
- **超区间调整**：新增待审批记录 `PENDING`，建议状态 `PENDING_APPROVAL`，`finalQty` 保持当前已确认量（通常为建议量）。
- **批准**：管理员或区域督导填写复核意见，建议 `finalQty = afterQty`、状态 `APPROVED`，调整记录变为 `APPROVED`。
- **驳回**：必须填写驳回原因，调整记录变为 `REJECTED`，建议恢复为建议量并变为 `REJECTED`；店长可再次提交调整。
- **已确认/待审批不可重复调整**：建议处于 `PENDING_APPROVAL` 或 `APPROVED` 时，店长不能再次提交调整；可调整状态仅为 `OPEN` 与 `REJECTED`。
- **隔离约束**：店长只能调整所属门店的建议，不能进入审批中心；管理员/督导不能复核自己发起的调整。审批状态变更写库时使用事务并校验当前状态，防止重复审批。

## 配置项

后端 `application.yml` 支持环境变量覆盖：

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | 后端 HTTP 端口 |
| `DB_HOST` | `localhost` | MySQL 主机 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `chainfresh_replenish` | 数据库名 |
| `DB_USERNAME` | `root` | 数据库用户 |
| `DB_PASSWORD` | 空 | 数据库密码 |
| `APP_JWT_SECRET` | 本地演示密钥 | JWT HMAC 密钥，生产必须替换 |
| `APP_JWT_TTL_MINUTES` | `480` | 登录令牌有效分钟数 |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | 允许跨域的来源，逗号分隔 |
| `APP_AUTO_GENERATE_SUGGESTIONS` | `true` | 当天无建议时是否自动生成 |

前端环境变量见 [frontend/.env.example](frontend/.env.example)。后端完整配置见 [application.yml](backend/src/main/resources/application.yml)。

## 测试与验收

```powershell
# 后端：规则引擎 JUnit 单元测试（5 项）
cd backend
.\mvnw.cmd test

# 后端打包
.\mvnw.cmd clean package

# 前端：生产构建
cd ..\frontend
npm run build
```

本项目在开发阶段已使用真实 MySQL、真实后端和真实浏览器（无头 Chrome）完成联调，覆盖管理员、区域督导、店长三种角色，包含“区间内自动确认”“超区间提交→督导审批→店长看到最终确认量”“新增/编辑/停用门店与食材”“重复编码和非法箱规校验”“无权访问 403 页面”“当日建议重复生成幂等”等场景。验收脚本属于开发期临时验证工具，不随基础工程交付；仓库内可重复执行的自动化测试为计算器单元测试。详细测试矩阵、环境和结果见 [docs/验收记录.md](docs/验收记录.md)。

接口清单、请求/响应字段、角色矩阵和状态机说明见 [docs/架构与接口说明.md](docs/架构与接口说明.md)。

## 安全与生产化提示

- 所有业务接口除登录和健康检查外均要求 `Authorization: Bearer <token>`；JWT 中仅放用户标识与角色声明，密码使用 BCrypt 哈希存储。
- 前端路由守卫只负责交互体验，**真正的权限控制在后端** `@PreAuthorize` 与数据范围校验；前端隐藏按钮不能替代后端鉴权。
- 演示环境使用明文 HTTP 与本机代理，生产环境应启用 HTTPS、限制 CORS、配置强随机 JWT 密钥并定期轮换。
- 当前未实现令牌刷新、登出黑名单、登录限流、验证码、操作日志导出与多租户隔离；如需公网部署应先补齐这些能力。
- 当前销量与库存为演示数据，尚未提供录入/导入页面及供应商维护页面；这些是后续扩展点，而非现有已实现功能。

## 后续可扩展方向

1. 接入 POS/销售流水与 WMS 实时库存，支持按营业时段、节假日、促销活动修正需求。
2. 把规则基线升级为可回测的时序预测模型，并用 A/B 或影子模式验证命中率与缺货率。
3. 增加采购订单、到货入库、在途核销的闭环，以及供应商报价与交期维护。
4. 增加调整记录的导出、操作审计查询与移动端店长工作台。
5. 补充 Testcontainers 集成测试、OpenAPI 文档与 CI/CD 流水线。

---

**鲜链智补 · Fresh Link** — 让每一份食材，都在需要时抵达。  
版本：`0.1.0`（课程实训基础版本）
