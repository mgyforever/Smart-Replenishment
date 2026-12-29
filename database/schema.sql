-- 鲜链智补 · 连锁餐饮门店订货与库存智能补货系统
-- MySQL 8.0+；本脚本会重建业务表，请勿直接在生产库执行。

CREATE DATABASE IF NOT EXISTS chainfresh_replenish
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE chainfresh_replenish;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS suggestion_adjustment;
DROP TABLE IF EXISTS suggestion;
DROP TABLE IF EXISTS sales_daily;
DROP TABLE IF EXISTS inventory;
DROP TABLE IF EXISTS ingredient_supply_term;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS ingredient;
DROP TABLE IF EXISTS supplier;
DROP TABLE IF EXISTS store;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE store (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(50) NOT NULL,
    region VARCHAR(30) NOT NULL,
    address VARCHAR(120) NOT NULL,
    manager_name VARCHAR(30) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_store_code UNIQUE (code),
    CONSTRAINT uk_store_name UNIQUE (name)
) COMMENT '门店档案';

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(30) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    display_name VARCHAR(30) NOT NULL,
    role VARCHAR(20) NOT NULL,
    store_id BIGINT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_username UNIQUE (username),
    CONSTRAINT fk_user_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT chk_user_role CHECK (role IN ('ADMIN', 'SUPERVISOR', 'MANAGER'))
) COMMENT '系统账号，店长绑定门店';

CREATE TABLE supplier (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    contact_name VARCHAR(30) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    lead_time_days INT NOT NULL DEFAULT 3,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_supplier_name UNIQUE (name)
) COMMENT '供应商档案';

CREATE TABLE ingredient (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sku_code VARCHAR(24) NOT NULL,
    name VARCHAR(60) NOT NULL,
    category VARCHAR(30) NOT NULL,
    unit VARCHAR(10) NOT NULL,
    shelf_life_days INT NOT NULL,
    storage_type VARCHAR(16) NOT NULL,
    description VARCHAR(200) NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_ingredient_sku UNIQUE (sku_code),
    CONSTRAINT chk_ingredient_storage CHECK (storage_type IN ('AMBIENT', 'CHILLED', 'FROZEN'))
) COMMENT '食材主数据';

CREATE TABLE ingredient_supply_term (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ingredient_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    box_spec DECIMAL(12, 2) NOT NULL,
    moq_boxes INT NOT NULL,
    lead_time_days INT NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_term_ingredient UNIQUE (ingredient_id),
    CONSTRAINT fk_term_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id),
    CONSTRAINT fk_term_supplier FOREIGN KEY (supplier_id) REFERENCES supplier (id),
    CONSTRAINT chk_term_box CHECK (box_spec > 0),
    CONSTRAINT chk_term_moq CHECK (moq_boxes > 0),
    CONSTRAINT chk_term_lead CHECK (lead_time_days >= 0),
    CONSTRAINT chk_term_price CHECK (unit_price >= 0)
) COMMENT '食材采购条款（当前每种食材一个有效条款）';

CREATE TABLE inventory (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    store_id BIGINT NOT NULL,
    ingredient_id BIGINT NOT NULL,
    on_hand_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    in_transit_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    safety_stock_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_inventory_store_ingredient UNIQUE (store_id, ingredient_id),
    CONSTRAINT fk_inventory_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT fk_inventory_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id),
    CONSTRAINT chk_inventory_qty CHECK (on_hand_qty >= 0 AND in_transit_qty >= 0 AND safety_stock_qty >= 0)
) COMMENT '门店库存快照';

CREATE TABLE sales_daily (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    store_id BIGINT NOT NULL,
    ingredient_id BIGINT NOT NULL,
    biz_date DATE NOT NULL,
    qty DECIMAL(14, 2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sales_store_ingredient_date UNIQUE (store_id, ingredient_id, biz_date),
    CONSTRAINT fk_sales_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT fk_sales_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id),
    CONSTRAINT chk_sales_qty CHECK (qty >= 0),
    INDEX idx_sales_store_date (store_id, biz_date)
) COMMENT '门店食材日销量';

CREATE TABLE suggestion (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    store_id BIGINT NOT NULL,
    ingredient_id BIGINT NOT NULL,
    suggestion_date DATE NOT NULL,
    average_daily_qty DECIMAL(14, 4) NOT NULL DEFAULT 0,
    forecast_qty DECIMAL(14, 4) NOT NULL DEFAULT 0,
    on_hand_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    in_transit_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    safety_stock_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    target_qty DECIMAL(14, 4) NOT NULL DEFAULT 0,
    net_requirement DECIMAL(14, 4) NOT NULL DEFAULT 0,
    lower_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    recommended_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    upper_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    adjusted_qty DECIMAL(14, 2) NULL,
    final_qty DECIMAL(14, 2) NOT NULL DEFAULT 0,
    data_days INT NOT NULL DEFAULT 0,
    lead_time_days INT NOT NULL,
    box_spec DECIMAL(12, 2) NOT NULL,
    moq_boxes INT NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    confidence VARCHAR(10) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'OPEN',
    generated_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    version INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_suggestion_store_ingredient_date UNIQUE (store_id, ingredient_id, suggestion_date),
    CONSTRAINT fk_suggestion_store FOREIGN KEY (store_id) REFERENCES store (id),
    CONSTRAINT fk_suggestion_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id),
    CONSTRAINT chk_suggestion_status CHECK (status IN ('OPEN', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_suggestion_confidence CHECK (confidence IN ('HIGH', 'MEDIUM', 'LOW')),
    CONSTRAINT chk_suggestion_qty CHECK (lower_qty >= 0 AND recommended_qty >= 0 AND upper_qty >= 0
        AND final_qty >= 0 AND (adjusted_qty IS NULL OR adjusted_qty >= 0)),
    INDEX idx_suggestion_date_store (suggestion_date, store_id),
    INDEX idx_suggestion_status_date (status, suggestion_date)
) COMMENT '补货建议（包含生成时点解释快照与最终确认量）';

CREATE TABLE suggestion_adjustment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    suggestion_id BIGINT NOT NULL,
    before_qty DECIMAL(14, 2) NOT NULL,
    after_qty DECIMAL(14, 2) NOT NULL,
    reason VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL,
    requested_by BIGINT NOT NULL,
    reviewed_by BIGINT NULL,
    review_comment VARCHAR(200) NULL,
    created_at DATETIME NOT NULL,
    reviewed_at DATETIME NULL,
    CONSTRAINT fk_adjustment_suggestion FOREIGN KEY (suggestion_id) REFERENCES suggestion (id),
    CONSTRAINT fk_adjustment_requester FOREIGN KEY (requested_by) REFERENCES sys_user (id),
    CONSTRAINT fk_adjustment_reviewer FOREIGN KEY (reviewed_by) REFERENCES sys_user (id),
    CONSTRAINT chk_adjustment_status CHECK (status IN ('PENDING', 'AUTO_APPROVED', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_adjustment_qty CHECK (before_qty >= 0 AND after_qty >= 0),
    INDEX idx_adjustment_suggestion (suggestion_id),
    INDEX idx_adjustment_status_created (status, created_at)
) COMMENT '补货量调整与超限审批记录';
