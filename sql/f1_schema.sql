-- F1 md_ 前缀表：主数据与数据接入（负责人：罗彬 20243063）
-- 13 张表：md_store、md_supplier、md_sku、md_unit_conversion、md_dish、md_dish_bom、
--          md_sales_daily_snapshot、md_user、md_user_store、md_user_region、
--          md_promo_calendar、md_import_exception、md_store_assortment
-- MySQL 8.0 / InnoDB / utf8mb4_0900_ai_ci；可重复执行（不 DROP、不 USE）。
-- 跨模块只存 ID 不建外键；本文件里的外键均为 md_ 模块内部关系（编码规范 §8.1）。

CREATE TABLE IF NOT EXISTS md_store (
  store_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '门店主键',
  store_code   VARCHAR(32)  NOT NULL                COMMENT '门店编码（业务唯一键）',
  store_name   VARCHAR(100) NOT NULL                COMMENT '门店名称',
  store_type   VARCHAR(20)  NOT NULL DEFAULT 'STANDARD' COMMENT '店型：STANDARD 标准店 / FLAGSHIP 旗舰店',
  city         VARCHAR(50)  NOT NULL                COMMENT '城市',
  region_id    VARCHAR(16)  NOT NULL DEFAULT 'R01'  COMMENT '所属区域编码（督导数据范围：md_user_region.region_id → 本列）',
  open_date    DATE         NULL                    COMMENT '开业日期',
  status       VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (store_id),
  UNIQUE KEY uk_store_code (store_code),
  KEY idx_store_region (region_id) COMMENT '按区域查门店（督导数据范围）',
  CONSTRAINT ck_store_type CHECK (store_type IN ('STANDARD', 'FLAGSHIP')),
  CONSTRAINT ck_store_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '门店主数据（F1）';

CREATE TABLE IF NOT EXISTS md_supplier (
  supplier_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '供应商主键',
  supplier_code   VARCHAR(32)  NOT NULL                COMMENT '供应商编码',
  supplier_name   VARCHAR(100) NOT NULL                COMMENT '供应商名称',
  contact_name    VARCHAR(50)  NULL                    COMMENT '联系人',
  contact_phone   VARCHAR(20)  NULL                    COMMENT '联系电话',
  lead_time_days  INT          NOT NULL DEFAULT 1      COMMENT '提前期（天）',
  status          VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED / DISABLED',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (supplier_id),
  UNIQUE KEY uk_supplier_code (supplier_code),
  CONSTRAINT ck_supplier_lead CHECK (lead_time_days >= 0),
  CONSTRAINT ck_supplier_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '供应商主数据（F1）';

CREATE TABLE IF NOT EXISTS md_sku (
  sku_id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'SKU 主键',
  sku_code        VARCHAR(32)   NOT NULL                COMMENT 'SKU 编码',
  sku_name        VARCHAR(100)  NOT NULL                COMMENT 'SKU 名称',
  category_code   VARCHAR(32)   NOT NULL                COMMENT '品类编码',
  base_unit       VARCHAR(16)   NOT NULL                COMMENT '基本单位（库存/销售统一按此单位）',
  shelf_life_days INT           NOT NULL                COMMENT '保质期（天）',
  supplier_id     BIGINT        NOT NULL                COMMENT '主供应商（md_supplier.supplier_id）',
  std_cost        DECIMAL(14,4) NOT NULL DEFAULT 0.0000 COMMENT '标准成本（元/基本单位）',
  status          VARCHAR(20)   NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED / DISABLED',
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (sku_id),
  UNIQUE KEY uk_sku_code (sku_code),
  KEY idx_sku_supplier (supplier_id) COMMENT '按主供应商查 SKU',
  KEY idx_sku_status (status) COMMENT '按状态筛选 SKU',
  CONSTRAINT fk_sku_supplier FOREIGN KEY (supplier_id) REFERENCES md_supplier (supplier_id),
  CONSTRAINT ck_sku_shelf CHECK (shelf_life_days > 0),
  CONSTRAINT ck_sku_cost CHECK (std_cost >= 0),
  CONSTRAINT ck_sku_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品/SKU 主数据（F1）';

CREATE TABLE IF NOT EXISTS md_unit_conversion (
  conversion_id BIGINT        NOT NULL AUTO_INCREMENT COMMENT '换算主键',
  sku_id        BIGINT        NOT NULL                COMMENT 'SKU 主键',
  from_unit     VARCHAR(16)   NOT NULL                COMMENT '源单位',
  to_unit       VARCHAR(16)   NOT NULL                COMMENT '目标单位',
  factor        DECIMAL(12,6) NOT NULL                COMMENT '换算系数：1 from_unit = factor to_unit',
  is_base       TINYINT       NOT NULL DEFAULT 0      COMMENT '是否基本单位行：1 是（每个 SKU 有且仅有一条）/ 0 否',
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (conversion_id),
  UNIQUE KEY uk_uc_sku_unit (sku_id, from_unit, to_unit),
  KEY idx_uc_sku (sku_id) COMMENT '按 SKU 取全部换算',
  CONSTRAINT fk_uc_sku FOREIGN KEY (sku_id) REFERENCES md_sku (sku_id),
  CONSTRAINT ck_uc_factor CHECK (factor > 0),
  CONSTRAINT ck_uc_base CHECK (is_base IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'SKU 单位换算（F1；每个 SKU 必须且仅有一条 is_base=1，由 Service 校验）';

CREATE TABLE IF NOT EXISTS md_dish (
  dish_id        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '菜品主键',
  dish_code      VARCHAR(32)   NOT NULL                COMMENT '菜品编码',
  dish_name      VARCHAR(100)  NOT NULL                COMMENT '菜品名称',
  dish_category  VARCHAR(32)   NOT NULL                COMMENT '菜品分类',
  sale_price     DECIMAL(14,2) NOT NULL DEFAULT 0.00   COMMENT '售价（元）',
  status         VARCHAR(20)   NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED / DISABLED',
  effective_date DATE          NOT NULL                COMMENT '生效日期',
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (dish_id),
  UNIQUE KEY uk_dish_code (dish_code),
  CONSTRAINT ck_dish_price CHECK (sale_price >= 0),
  CONSTRAINT ck_dish_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菜品主数据（F1）';

CREATE TABLE IF NOT EXISTS md_dish_bom (
  bom_id       BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'BOM 行主键',
  dish_id      BIGINT        NOT NULL                COMMENT '菜品主键',
  sku_id       BIGINT        NOT NULL                COMMENT '原料 SKU 主键',
  qty_per_dish DECIMAL(14,3) NOT NULL                COMMENT '每份菜品消耗量（基本单位）',
  unit         VARCHAR(16)   NOT NULL                COMMENT '用量单位（= SKU 基本单位）',
  loss_rate    DECIMAL(5,4)  NOT NULL DEFAULT 0.0000 COMMENT '损耗率（0–1）',
  is_optional  TINYINT       NOT NULL DEFAULT 0      COMMENT '是否可替换/可选项：1 是 / 0 否',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (bom_id),
  UNIQUE KEY uk_bom_dish_sku (dish_id, sku_id),
  KEY idx_bom_sku (sku_id) COMMENT '按原料反查菜品',
  CONSTRAINT fk_bom_dish FOREIGN KEY (dish_id) REFERENCES md_dish (dish_id),
  CONSTRAINT fk_bom_sku FOREIGN KEY (sku_id) REFERENCES md_sku (sku_id),
  CONSTRAINT ck_bom_qty CHECK (qty_per_dish > 0),
  CONSTRAINT ck_bom_loss CHECK (loss_rate >= 0 AND loss_rate <= 1),
  CONSTRAINT ck_bom_optional CHECK (is_optional IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菜品配方/BOM 明细（F1）';

CREATE TABLE IF NOT EXISTS md_sales_daily_snapshot (
  snapshot_id  BIGINT        NOT NULL AUTO_INCREMENT COMMENT '快照主键',
  store_id     BIGINT        NOT NULL                COMMENT '门店主键',
  sku_id       BIGINT        NOT NULL                COMMENT 'SKU 主键',
  sale_date    DATE          NOT NULL                COMMENT '营业日期',
  qty_sold     DECIMAL(14,3) NOT NULL DEFAULT 0.000  COMMENT '销售数量（基本单位）',
  sales_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00   COMMENT '销售金额（元）',
  batch_no     VARCHAR(40)   NOT NULL                COMMENT 'POS 导入批次号（POS-yyyyMMdd-门店2位-4位流水）',
  row_status   VARCHAR(20)   NOT NULL DEFAULT 'SUCCESS' COMMENT '行状态：SUCCESS 有效 / EXCEPTION 异常',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (snapshot_id),
  UNIQUE KEY uk_sales_store_sku_date (store_id, sku_id, sale_date),
  KEY idx_sales_store_date (store_id, sale_date) COMMENT '按门店+日期区间查销售（F2 预测、F6 指标）',
  KEY idx_sales_batch (batch_no) COMMENT '按导入批次查回',
  CONSTRAINT fk_sales_store FOREIGN KEY (store_id) REFERENCES md_store (store_id),
  CONSTRAINT fk_sales_sku FOREIGN KEY (sku_id) REFERENCES md_sku (sku_id),
  CONSTRAINT ck_sales_status CHECK (row_status IN ('SUCCESS', 'EXCEPTION'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'POS 日销售快照（门店×SKU×营业日，F1；有效快照唯一）';

CREATE TABLE IF NOT EXISTS md_user (
  user_id       BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  username      VARCHAR(32)  NOT NULL                COMMENT '登录名',
  password_hash VARCHAR(100) NOT NULL                COMMENT '密码哈希（BCrypt）',
  display_name  VARCHAR(50)  NOT NULL                COMMENT '姓名',
  role          VARCHAR(20)  NOT NULL                COMMENT '角色代码（编码规范 §2.1，8 选 1）',
  status        VARCHAR(20)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED 启用 / DISABLED 停用',
  last_login_at DATETIME     NULL                    COMMENT '最近登录时间',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_role (role) COMMENT '按角色查用户（审批人查找）',
  CONSTRAINT ck_user_role CHECK (role IN ('ADMIN', 'PLANNER', 'BUYER', 'SUPERVISOR', 'MANAGER', 'CHEF', 'CLERK', 'FINANCE')),
  CONSTRAINT ck_user_status CHECK (status IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户账号（F1，全组角色/审批人主数据）';

CREATE TABLE IF NOT EXISTS md_user_store (
  user_store_id BIGINT   NOT NULL AUTO_INCREMENT COMMENT '用户-门店关联主键',
  user_id       BIGINT   NOT NULL                COMMENT '用户主键',
  store_id      BIGINT   NOT NULL                COMMENT '门店主键',
  is_default    TINYINT  NOT NULL DEFAULT 0      COMMENT '是否默认门店：1 是 / 0 否',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (user_store_id),
  UNIQUE KEY uk_user_store (user_id, store_id),
  KEY idx_user_store_store (store_id) COMMENT '按门店查用户',
  CONSTRAINT fk_user_store_user FOREIGN KEY (user_id) REFERENCES md_user (user_id),
  CONSTRAINT fk_user_store_store FOREIGN KEY (store_id) REFERENCES md_store (store_id),
  CONSTRAINT ck_user_store_default CHECK (is_default IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户可访问门店（MANAGER/CHEF/CLERK 数据范围，F1）';

CREATE TABLE IF NOT EXISTS md_user_region (
  user_region_id BIGINT      NOT NULL AUTO_INCREMENT COMMENT '用户-区域关联主键',
  user_id        BIGINT      NOT NULL                COMMENT '用户主键',
  region_id      VARCHAR(16) NOT NULL                COMMENT '区域编码（对应 md_store.region_id）',
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (user_region_id),
  UNIQUE KEY uk_user_region (user_id, region_id),
  KEY idx_user_region_region (region_id) COMMENT '按区域查督导',
  CONSTRAINT fk_user_region_user FOREIGN KEY (user_id) REFERENCES md_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户负责区域（SUPERVISOR 数据范围，F1）';

CREATE TABLE IF NOT EXISTS md_promo_calendar (
  calendar_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日历事件主键',
  store_id      BIGINT       NOT NULL                COMMENT '门店主键',
  event_date    DATE         NOT NULL                COMMENT '事件日期',
  event_type    VARCHAR(20)  NOT NULL                COMMENT '类型：PROMO 促销 / GROUP_MEAL 团餐 / HOLIDAY 节假日',
  event_name    VARCHAR(100) NOT NULL                COMMENT '事件名称',
  uplift_factor DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '销量提升系数（如 1.3500 = +35%）',
  note          VARCHAR(200) NULL                    COMMENT '备注',
  created_by    BIGINT       NULL                    COMMENT '创建人（md_user.user_id）',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (calendar_id),
  KEY idx_cal_store_date (store_id, event_date) COMMENT '按门店+日期区间查日历（F2 预测）',
  CONSTRAINT fk_cal_store FOREIGN KEY (store_id) REFERENCES md_store (store_id),
  CONSTRAINT ck_cal_type CHECK (event_type IN ('PROMO', 'GROUP_MEAL', 'HOLIDAY')),
  CONSTRAINT ck_cal_uplift CHECK (uplift_factor > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '促销/团餐/节假日日历（F1，F2 预测读）';

CREATE TABLE IF NOT EXISTS md_import_exception (
  exception_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '异常行主键',
  batch_no      VARCHAR(40)  NOT NULL                COMMENT 'POS 导入批次号',
  source_row_no INT          NOT NULL                COMMENT '来源文件行号（含表头，从 1 起）',
  error_code    VARCHAR(32)  NOT NULL                COMMENT '异常类型编码（如 SKU_NOT_FOUND / NEG_QTY / DUPLICATE）',
  error_msg     VARCHAR(200) NOT NULL                COMMENT '异常说明',
  raw_payload   VARCHAR(500) NULL                    COMMENT '原始行内容（JSON 文本）',
  corrected_payload VARCHAR(500) NULL                COMMENT '修正后的行内容（JSON 文本，UC-15）',
  row_status    VARCHAR(20)  NOT NULL DEFAULT 'OPEN' COMMENT '处理状态：OPEN 待处理 / FIXED 已修正 / DISCARDED 已丢弃',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (exception_id),
  KEY idx_import_batch (batch_no, row_status) COMMENT '按批次查异常清单（UC-15）',
  UNIQUE KEY uk_import_batch_row (batch_no, source_row_no) COMMENT '同批次来源行号唯一，保证重导可追溯',
  CONSTRAINT ck_import_status CHECK (row_status IN ('OPEN', 'FIXED', 'DISCARDED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'POS 导入异常行（F1，UC-15 按来源行号追溯）';

-- 增量迁移（v1.1）：老库已存在 md_import_exception 时，CREATE TABLE IF NOT EXISTS 不会补列/补索引；
-- MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，这里用 information_schema + 预处理语句做幂等补丁（新库为 no-op）。
SET @ddl := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE md_import_exception ADD COLUMN corrected_payload VARCHAR(500) NULL COMMENT ''修正后的行内容（JSON 文本，UC-15）'' AFTER raw_payload',
  'SELECT 1')
  FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'md_import_exception' AND column_name = 'corrected_payload');
PREPARE sr_f1_add_col FROM @ddl; EXECUTE sr_f1_add_col; DEALLOCATE PREPARE sr_f1_add_col;

SET @ddl := (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE md_import_exception ADD UNIQUE KEY uk_import_batch_row (batch_no, source_row_no) COMMENT ''同批次来源行号唯一，保证重导可追溯''',
  'SELECT 1')
  FROM information_schema.statistics
  WHERE table_schema = DATABASE() AND table_name = 'md_import_exception' AND index_name = 'uk_import_batch_row');
PREPARE sr_f1_add_idx FROM @ddl; EXECUTE sr_f1_add_idx; DEALLOCATE PREPARE sr_f1_add_idx;

CREATE TABLE IF NOT EXISTS md_store_assortment (
  assortment_id  BIGINT   NOT NULL AUTO_INCREMENT COMMENT '在售清单主键',
  store_id       BIGINT   NOT NULL                COMMENT '门店主键',
  sku_id         BIGINT   NOT NULL                COMMENT 'SKU 主键',
  is_on_sale     TINYINT  NOT NULL DEFAULT 1      COMMENT '是否在售：1 是 / 0 否',
  effective_from DATE     NOT NULL                COMMENT '生效起日',
  effective_to   DATE     NULL                    COMMENT '生效止日（NULL = 长期）',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (assortment_id),
  UNIQUE KEY uk_store_sku (store_id, sku_id),
  KEY idx_assort_sku (sku_id) COMMENT '按 SKU 查在售门店',
  CONSTRAINT fk_assort_store FOREIGN KEY (store_id) REFERENCES md_store (store_id),
  CONSTRAINT fk_assort_sku FOREIGN KEY (sku_id) REFERENCES md_sku (sku_id),
  CONSTRAINT ck_assort_on_sale CHECK (is_on_sale IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '门店在售 SKU 清单（F1，F6 缺货率应售条数分母）';
