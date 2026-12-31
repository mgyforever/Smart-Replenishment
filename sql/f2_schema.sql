-- F2 rp_ 前缀表：智能补货建议（负责人：孟远 20243067）
-- 5 张表：rp_param、rp_forecast、rp_suggestion、rp_suggestion_item、rp_backtest
-- MySQL 8.0 / InnoDB / utf8mb4_0900_ai_ci；可重复执行（不 DROP、不 USE）。
-- 说明：跨模块只存 ID 不建外键；模块内 fk_item_sug / fk_item_forecast 物理外键。

-- ① 补货参数：按“门店×SKU×生效日期”版本化，生成建议时取 effective_date <= sugDate 的最新一条
CREATE TABLE IF NOT EXISTS rp_param (
  param_id        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '参数主键',
  store_id        BIGINT        NOT NULL                COMMENT '门店 ID（md_store.store_id，不建外键）',
  sku_id          BIGINT        NOT NULL                COMMENT 'SKU ID（md_sku.sku_id，不建外键）',
  lead_time_days  INT           NOT NULL DEFAULT 1      COMMENT '提前期 L（天）',
  service_level   DECIMAL(5,4)  NOT NULL DEFAULT 0.9500 COMMENT '服务水平（0.80–0.99）',
  moq             DECIMAL(14,3) NOT NULL DEFAULT 1.000  COMMENT '最小订货量（基本单位）',
  carton_qty      DECIMAL(14,3) NOT NULL DEFAULT 1.000  COMMENT '箱规（基本单位）',
  avg_window_days INT           NOT NULL DEFAULT 28     COMMENT '预测历史窗口（天）',
  effective_date  DATE          NOT NULL                COMMENT '生效日期',
  is_active       TINYINT       NOT NULL DEFAULT 1      COMMENT '是否启用：1 是 / 0 否',
  updated_by      BIGINT        NULL                    COMMENT '修改人（md_user.user_id）',
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (param_id),
  UNIQUE KEY uk_param (store_id, sku_id, effective_date),
  KEY idx_param_lookup (store_id, sku_id, is_active, effective_date) COMMENT '取生效参数：store_id+sku_id+is_active=1+effective_date<=sugDate 取最新',
  CONSTRAINT ck_param_sl CHECK (service_level > 0 AND service_level < 1),
  CONSTRAINT ck_param_qty CHECK (lead_time_days >= 0 AND moq > 0 AND carton_qty > 0 AND avg_window_days BETWEEN 7 AND 56)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '补货参数（F2，按生效日期版本化）';

-- ② 需求预测：一次生成写一条；同一 (店, SKU, 预测目标日, 模型版本) 唯一
CREATE TABLE IF NOT EXISTS rp_forecast (
  forecast_id   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '预测主键',
  store_id      BIGINT        NOT NULL                COMMENT '门店 ID',
  sku_id        BIGINT        NOT NULL                COMMENT 'SKU ID',
  forecast_date DATE          NOT NULL                COMMENT '预测目标日',
  pred_qty      DECIMAL(14,3) NOT NULL                COMMENT '预测量 y（日均，基本单位）',
  lower_qty     DECIMAL(14,3) NULL                    COMMENT '预测区间下限 lo',
  upper_qty     DECIMAL(14,3) NULL                    COMMENT '预测区间上限 hi',
  model_version VARCHAR(20)   NOT NULL                COMMENT '模型版本（如 v1.0）',
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (forecast_id),
  UNIQUE KEY uk_forecast (store_id, sku_id, forecast_date, model_version),
  KEY idx_forecast_date (store_id, forecast_date) COMMENT '按门店+预测日查预测',
  CONSTRAINT ck_forecast_qty CHECK (pred_qty >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '需求预测（F2）';

-- ③ 补货建议头：同店同日同模式多版本（手动重算 version_no+1）；同一时刻只有一条 PUBLISHED
CREATE TABLE IF NOT EXISTS rp_suggestion (
  sug_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '建议头主键',
  store_id      BIGINT       NOT NULL                COMMENT '门店 ID',
  sug_date      DATE         NOT NULL                COMMENT '建议日期（预测目标日）',
  generate_mode VARCHAR(10)  NOT NULL COMMENT '生成方式：SCHEDULED 定时 / MANUAL 手动重算',
  version_no    INT          NOT NULL DEFAULT 1      COMMENT '版本号（同店同日递增）',
  status        VARCHAR(12)  NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT / PUBLISHED / SUPERSEDED',
  created_by    BIGINT       NULL COMMENT '手动重算为操作人 userId；定时为 NULL',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  published_at  DATETIME     NULL                    COMMENT '发布时间',
  PRIMARY KEY (sug_id),
  UNIQUE KEY uk_suggestion_ver (store_id, sug_date, generate_mode, version_no),
  KEY idx_suggestion_active (store_id, sug_date, status) COMMENT '读当日 PUBLISHED 建议',
  CONSTRAINT ck_sug_mode CHECK (generate_mode IN ('SCHEDULED', 'MANUAL')),
  CONSTRAINT ck_sug_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'SUPERSEDED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '补货建议头（F2）';

-- ④ 建议明细：四因素 + 净需求 + 建议量 + 建议区间 + 置信度 + 约束说明（算法降级标记）
--    另存用于“解释”的快照列（forecast_method / sigma / service_level / lead_time_days / moq / carton_qty / sample_weeks），
--    保证隔日重算参数变化后仍能还原当日计算账本（编码规范 §8.2 F2 冻结列 + F2 解释列）。
CREATE TABLE IF NOT EXISTS rp_suggestion_item (
  item_id         BIGINT        NOT NULL AUTO_INCREMENT COMMENT '明细主键',
  sug_id          BIGINT        NOT NULL                COMMENT '建议头 ID',
  forecast_id     BIGINT        NULL                    COMMENT '需求预测 ID（rp_forecast.forecast_id）',
  sku_id          BIGINT        NOT NULL                COMMENT 'SKU ID',
  forecast_qty    DECIMAL(14,3) NOT NULL                COMMENT '预测量 y',
  safety_stock    DECIMAL(14,3) NOT NULL                COMMENT '安全库存 SS',
  target_stock    DECIMAL(14,3) NOT NULL                COMMENT '目标库存 S',
  available_qty   DECIMAL(14,3) NOT NULL                COMMENT '可用库存',
  in_transit_qty  DECIMAL(14,3) NOT NULL DEFAULT 0.000  COMMENT '在途量',
  net_demand      DECIMAL(14,3) NOT NULL                COMMENT '净需求 QD',
  suggest_qty     DECIMAL(14,3) NOT NULL                COMMENT '建议量 Q（已按箱规取整且 ≥ MOQ，效期封顶后）',
  suggest_min     DECIMAL(14,3) NULL                    COMMENT '建议区间下界（用预测下限复算）',
  suggest_max     DECIMAL(14,3) NULL                    COMMENT '建议区间上界（用预测上限复算）',
  confidence      VARCHAR(4)    NULL                    COMMENT '置信度：高 / 中 / 低',
  constraint_note VARCHAR(200)  NULL                    COMMENT '约束说明（取整 / MOQ / 效期封顶 / 冷启动 / 降级）',
  algo_degraded   TINYINT       NOT NULL DEFAULT 0      COMMENT '算法降级标记：1 已用 Java 降级算法 / 0 正常',
  forecast_method VARCHAR(16)   NULL                    COMMENT '预测方法：HW / WMA / AVG4 / COLD_START',
  sigma           DECIMAL(14,3) NULL                    COMMENT '残差标准差 σ（计算快照）',
  service_level   DECIMAL(5,4)  NULL                    COMMENT '服务水平快照',
  lead_time_days  INT           NULL                    COMMENT '提前期快照（天）',
  moq             DECIMAL(14,3) NULL                    COMMENT 'MOQ 快照',
  carton_qty      DECIMAL(14,3) NULL                    COMMENT '箱规快照',
  sample_weeks    INT           NULL                    COMMENT '有效周数（置信度依据）',
  PRIMARY KEY (item_id),
  UNIQUE KEY uk_item (sug_id, sku_id),
  KEY idx_item_forecast (forecast_id) COMMENT '按预测反查明细',
  KEY idx_item_sku (sku_id) COMMENT '按 SKU 查历史建议',
  CONSTRAINT fk_item_sug FOREIGN KEY (sug_id) REFERENCES rp_suggestion (sug_id),
  CONSTRAINT fk_item_forecast FOREIGN KEY (forecast_id) REFERENCES rp_forecast (forecast_id),
  CONSTRAINT ck_item_qty CHECK (suggest_qty >= 0 AND net_demand >= 0 AND forecast_qty >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '补货建议明细（F2）';

-- ⑤ 回测记录：按门店、区间、分层（ALL/A/B/C）存 MAPE、Bias、样本数（mape/bias 为比例：0.0875 = 8.75%）
CREATE TABLE IF NOT EXISTS rp_backtest (
  bt_id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '回测主键',
  store_id      BIGINT       NOT NULL                COMMENT '门店 ID',
  start_date    DATE         NOT NULL                COMMENT '回测开始日期',
  end_date      DATE         NOT NULL                COMMENT '回测结束日期',
  scope         VARCHAR(8)   NOT NULL DEFAULT 'ALL'  COMMENT '分层：ALL / A / B / C',
  mape          DECIMAL(8,4) NULL                    COMMENT 'MAPE（比例，只统计 actual>0）',
  bias          DECIMAL(8,4) NULL                    COMMENT 'Bias = Σ(pred−actual)/Σactual（比例）',
  sample_count  INT          NOT NULL DEFAULT 0      COMMENT '样本数',
  model_version VARCHAR(20)  NOT NULL                COMMENT '模型版本',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (bt_id),
  KEY idx_backtest_store (store_id, end_date) COMMENT '按门店+区间查回测',
  CONSTRAINT ck_bt_scope CHECK (scope IN ('ALL', 'A', 'B', 'C'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '回测记录（F2）';
