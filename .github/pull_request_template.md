## 改了什么

- 模块 / 用例：
- 改动点：

## 改动文件（自查：是否都在自己模块内？）

- [ ] 只改了 `module/fX/**`、`sql/fX_*.sql`、`views/<模块>/**`、`api/<模块>.ts`、`types/<模块>.ts`、`router/modules/<模块>.ts`（算法：`app/routers/fX_*.py`、`core/schemas_fX.py`、`tests/test_fX_*.py`）
- [ ] 未改 `common/**`、`pom.xml`、`application.yml`、`package.json`、`vite.config.ts`、`src/main.ts`、`src/api/request.ts`、`src/router/index.ts`、`layouts/**`、`AppSidebar.vue`、`AppTopbar.vue`、`FastAPIProject/app/main.py`、`app/core/security.py`、`requirements.txt`、`docs/**`、`README.md`、`AGENTS.md`
- [ ] 未提交 `.env`、密钥、`node_modules/`、`target/`、`.idea/`、`dist/`、`__pycache__/`

## 口径确认

- [ ] 表 / 字段 / 枚举 / 接口 / 错误码 均已在 `docs/CODING_GUIDE.md` 登记，没有自创
- [ ] 跨模块只用门面接口（或本模块不涉及）
- [ ] 若新增了接口 / 字段 / 口径 / 门面方法：已在群里报 PM，并已更新 `docs/CODING_GUIDE.md`（由 PM 改）
- [ ] 权限与门店范围校验已做（越权返回 403 / code 40300）

## 怎么测的

- [ ] 后端：`./mvnw -q -DskipTests compile` / `./mvnw test`
- [ ] 算法：`python -m pytest -q`（在 `FastAPIProject`，`.venv` 已激活）
- [ ] 前端：`npm run type-check && npm run build`
- [ ] 接口冒烟（命令 + 结果）：
- [ ] 页面手点一遍，浏览器控制台无报错

## 截图 / 备注
