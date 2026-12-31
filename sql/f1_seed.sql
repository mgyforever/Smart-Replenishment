-- F1 md_ 前缀表：种子数据（负责人：罗彬 20243063）
-- 幂等（INSERT ... ON DUPLICATE KEY UPDATE，MySQL 8.0.19+ 行别名写法）；固定主键。
-- 口径：编码规范 §2.4（8 个种子账号密码统一 123456，BCrypt 哈希；2 门店；6 SKU；区域 R01）。
-- 演示数据：2 供应商、3 菜品与 8 行 BOM、3 天 POS 销售快照（2 门店×6 SKU×3 天）、4 条日历事件、在售清单 12 行、2 条导入异常示例。

-- 门店（S001 上海静安店 / S002 上海徐汇店，均属区域 R01）
INSERT INTO md_store (store_id, store_code, store_name, store_type, city, region_id, open_date, status) VALUES
  (1, 'S001', '上海静安店', 'STANDARD', '上海', 'R01', '2023-06-18', 'ENABLED'),
  (2, 'S002', '上海徐汇店', 'STANDARD', '上海', 'R01', '2024-03-02', 'ENABLED') AS n
ON DUPLICATE KEY UPDATE store_code = n.store_code, store_name = n.store_name, store_type = n.store_type, city = n.city, region_id = n.region_id, open_date = n.open_date, status = n.status;

-- 供应商
INSERT INTO md_supplier (supplier_id, supplier_code, supplier_name, contact_name, contact_phone, lead_time_days, status) VALUES
  (1, 'SUP001', '上海绿源农产品配送有限公司', '陈立', '021-55501001', 2, 'ENABLED'),
  (2, 'SUP002', '华东食品供应链有限公司', '王芳', '021-55501002', 3, 'ENABLED') AS n
ON DUPLICATE KEY UPDATE supplier_code = n.supplier_code, supplier_name = n.supplier_name, contact_name = n.contact_name, contact_phone = n.contact_phone, lead_time_days = n.lead_time_days, status = n.status;

-- SKU（含 std_cost 元/基本单位、shelf_life_days）
INSERT INTO md_sku (sku_id, sku_code, sku_name, category_code, base_unit, shelf_life_days, supplier_id, std_cost, status) VALUES
  (101, 'SKU101', '西兰花', 'VEG', 'kg', 5, 1, '8.5000', 'ENABLED'),
  (102, 'SKU102', '鸡腿肉', 'MEAT', 'kg', 3, 1, '26.0000', 'ENABLED'),
  (103, 'SKU103', '大米', 'GRAIN', 'kg', 180, 2, '6.2000', 'ENABLED'),
  (104, 'SKU104', '生抽', 'SAUCE', '瓶', 365, 2, '9.8000', 'ENABLED'),
  (105, 'SKU105', '鸡蛋', 'EGG', 'kg', 30, 1, '11.5000', 'ENABLED'),
  (106, 'SKU106', '食用油', 'OIL', 'L', 365, 2, '13.5000', 'ENABLED') AS n
ON DUPLICATE KEY UPDATE sku_code = n.sku_code, sku_name = n.sku_name, category_code = n.category_code, base_unit = n.base_unit, shelf_life_days = n.shelf_life_days, supplier_id = n.supplier_id, std_cost = n.std_cost, status = n.status;

-- 单位换算（每个 SKU 有且仅有一条 is_base=1）
INSERT INTO md_unit_conversion (conversion_id, sku_id, from_unit, to_unit, factor, is_base) VALUES
  (1001, 101, 'kg', 'kg', '1.000000', 1),
  (1002, 101, '箱', 'kg', '10.000000', 0),
  (1003, 102, 'kg', 'kg', '1.000000', 1),
  (1004, 102, '箱', 'kg', '10.000000', 0),
  (1005, 103, 'kg', 'kg', '1.000000', 1),
  (1006, 103, '袋', 'kg', '25.000000', 0),
  (1007, 104, '瓶', '瓶', '1.000000', 1),
  (1008, 104, '箱', '瓶', '12.000000', 0),
  (1009, 105, 'kg', 'kg', '1.000000', 1),
  (1010, 105, '箱', 'kg', '20.000000', 0),
  (1011, 106, 'L', 'L', '1.000000', 1),
  (1012, 106, '桶', 'L', '5.000000', 0),
  (1013, 106, '箱', 'L', '20.000000', 0) AS n
ON DUPLICATE KEY UPDATE sku_id = n.sku_id, from_unit = n.from_unit, to_unit = n.to_unit, factor = n.factor, is_base = n.is_base;

-- 菜品
INSERT INTO md_dish (dish_id, dish_code, dish_name, dish_category, sale_price, status, effective_date) VALUES
  (1, 'D001', '清炒西兰花', 'VEG', '22.00', 'ENABLED', '2023-06-18'),
  (2, 'D002', '西兰花炒鸡丁', 'MEAT', '32.00', 'ENABLED', '2023-06-18'),
  (3, 'D003', '蛋炒饭', 'STAPLE', '18.00', 'ENABLED', '2023-06-18') AS n
ON DUPLICATE KEY UPDATE dish_code = n.dish_code, dish_name = n.dish_name, dish_category = n.dish_category, sale_price = n.sale_price, status = n.status, effective_date = n.effective_date;

-- 菜品 BOM
INSERT INTO md_dish_bom (bom_id, dish_id, sku_id, qty_per_dish, unit, loss_rate, is_optional) VALUES
  (1, 1, 101, '0.250', 'kg', '0.0500', 0),
  (2, 2, 101, '0.200', 'kg', '0.0500', 0),
  (3, 2, 102, '0.150', 'kg', '0.0300', 0),
  (4, 2, 106, '0.020', 'L', '0.0100', 0),
  (5, 3, 103, '0.200', 'kg', '0.0200', 0),
  (6, 3, 105, '0.100', 'kg', '0.0200', 0),
  (7, 3, 106, '0.020', 'L', '0.0100', 0),
  (8, 3, 104, '0.010', '瓶', '0.0000', 0) AS n
ON DUPLICATE KEY UPDATE dish_id = n.dish_id, sku_id = n.sku_id, qty_per_dish = n.qty_per_dish, unit = n.unit, loss_rate = n.loss_rate, is_optional = n.is_optional;

-- 用户（userId 按 §2.1 固定；密码均为 123456 的 BCrypt 哈希）
INSERT INTO md_user (user_id, username, password_hash, display_name, role, status) VALUES
  (1, 'admin', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '系统管理员', 'ADMIN', 'ENABLED'),
  (3, 'planner', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '李敏', 'PLANNER', 'ENABLED'),
  (4, 'buyer', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '王强', 'BUYER', 'ENABLED'),
  (8, 'supervisor', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '周督导', 'SUPERVISOR', 'ENABLED'),
  (12, 'manager', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '张伟', 'MANAGER', 'ENABLED'),
  (21, 'chef', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '陈师傅', 'CHEF', 'ENABLED'),
  (22, 'clerk', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '刘库管', 'CLERK', 'ENABLED'),
  (31, 'finance', '$2a$10$gdgamw/ipHCi9X8T8l12d.8bqtSqVmcLJKdxmU6jgv7o8VsSriale', '赵会计', 'FINANCE', 'ENABLED') AS n
ON DUPLICATE KEY UPDATE username = n.username, password_hash = n.password_hash, display_name = n.display_name, role = n.role, status = n.status;

-- 用户可访问门店（店长/厨师长/库管 → 门店 1）
INSERT INTO md_user_store (user_store_id, user_id, store_id, is_default) VALUES
  (1, 12, 1, 1),
  (2, 21, 1, 1),
  (3, 22, 1, 1) AS n
ON DUPLICATE KEY UPDATE user_id = n.user_id, store_id = n.store_id, is_default = n.is_default;

-- 用户负责区域（督导 → R01 = 门店 1、2）
INSERT INTO md_user_region (user_region_id, user_id, region_id) VALUES
  (1, 8, 'R01') AS n
ON DUPLICATE KEY UPDATE user_id = n.user_id, region_id = n.region_id;

-- 促销/团餐/节假日日历
INSERT INTO md_promo_calendar (calendar_id, store_id, event_date, event_type, event_name, uplift_factor, note, created_by) VALUES
  (1, 1, '2026-12-31', 'GROUP_MEAL', '跨年团餐预订', '1.3500', '团餐订单集中，预计销量上浮 35%', 3),
  (2, 1, '2027-01-01', 'HOLIDAY', '元旦假期', '1.2500', '节假日客流增加', 3),
  (3, 2, '2026-12-31', 'GROUP_MEAL', '跨年团餐预订', '1.3000', '团餐订单集中', 3),
  (4, 2, '2027-01-01', 'HOLIDAY', '元旦假期', '1.2000', '节假日客流增加', 3) AS n
ON DUPLICATE KEY UPDATE store_id = n.store_id, event_date = n.event_date, event_type = n.event_type, event_name = n.event_name, uplift_factor = n.uplift_factor, note = n.note, created_by = n.created_by;

-- 门店在售 SKU 清单（两店均在售 6 个 SKU）
INSERT INTO md_store_assortment (assortment_id, store_id, sku_id, is_on_sale, effective_from) VALUES
  (1, 1, 101, 1, '2026-01-01'),
  (2, 1, 102, 1, '2026-01-01'),
  (3, 1, 103, 1, '2026-01-01'),
  (4, 1, 104, 1, '2026-01-01'),
  (5, 1, 105, 1, '2026-01-01'),
  (6, 1, 106, 1, '2026-01-01'),
  (7, 2, 101, 1, '2026-01-01'),
  (8, 2, 102, 1, '2026-01-01'),
  (9, 2, 103, 1, '2026-01-01'),
  (10, 2, 104, 1, '2026-01-01'),
  (11, 2, 105, 1, '2026-01-01'),
  (12, 2, 106, 1, '2026-01-01') AS n
ON DUPLICATE KEY UPDATE store_id = n.store_id, sku_id = n.sku_id, is_on_sale = n.is_on_sale, effective_from = n.effective_from;

-- POS 日销售快照（2026-12-28 ~ 2026-12-30，3 天）
INSERT INTO md_sales_daily_snapshot (snapshot_id, store_id, sku_id, sale_date, qty_sold, sales_amount, batch_no) VALUES
  (1, 1, 101, '2026-12-28', '12.500', '137.50', 'POS-20261228-01-0001'),
  (2, 1, 102, '2026-12-28', '20.000', '640.00', 'POS-20261228-01-0001'),
  (3, 1, 103, '2026-12-28', '35.000', '262.50', 'POS-20261228-01-0001'),
  (4, 1, 104, '2026-12-28', '8.000', '96.00', 'POS-20261228-01-0001'),
  (5, 1, 105, '2026-12-28', '15.000', '210.00', 'POS-20261228-01-0001'),
  (6, 1, 106, '2026-12-28', '6.000', '99.00', 'POS-20261228-01-0001'),
  (7, 1, 101, '2026-12-29', '14.000', '154.00', 'POS-20261229-01-0001'),
  (8, 1, 102, '2026-12-29', '22.500', '720.00', 'POS-20261229-01-0001'),
  (9, 1, 103, '2026-12-29', '38.000', '285.00', 'POS-20261229-01-0001'),
  (10, 1, 104, '2026-12-29', '9.000', '108.00', 'POS-20261229-01-0001'),
  (11, 1, 105, '2026-12-29', '16.500', '231.00', 'POS-20261229-01-0001'),
  (12, 1, 106, '2026-12-29', '6.500', '107.25', 'POS-20261229-01-0001'),
  (13, 1, 101, '2026-12-30', '11.800', '129.80', 'POS-20261230-01-0001'),
  (14, 1, 102, '2026-12-30', '19.000', '608.00', 'POS-20261230-01-0001'),
  (15, 1, 103, '2026-12-30', '33.500', '251.25', 'POS-20261230-01-0001'),
  (16, 1, 104, '2026-12-30', '7.500', '90.00', 'POS-20261230-01-0001'),
  (17, 1, 105, '2026-12-30', '14.000', '196.00', 'POS-20261230-01-0001'),
  (18, 1, 106, '2026-12-30', '5.500', '90.75', 'POS-20261230-01-0001'),
  (19, 2, 101, '2026-12-28', '10.000', '110.00', 'POS-20261228-02-0001'),
  (20, 2, 102, '2026-12-28', '16.000', '512.00', 'POS-20261228-02-0001'),
  (21, 2, 103, '2026-12-28', '28.000', '210.00', 'POS-20261228-02-0001'),
  (22, 2, 104, '2026-12-28', '6.000', '72.00', 'POS-20261228-02-0001'),
  (23, 2, 105, '2026-12-28', '12.000', '168.00', 'POS-20261228-02-0001'),
  (24, 2, 106, '2026-12-28', '5.000', '82.50', 'POS-20261228-02-0001'),
  (25, 2, 101, '2026-12-29', '11.500', '126.50', 'POS-20261229-02-0001'),
  (26, 2, 102, '2026-12-29', '18.000', '576.00', 'POS-20261229-02-0001'),
  (27, 2, 103, '2026-12-29', '30.500', '228.75', 'POS-20261229-02-0001'),
  (28, 2, 104, '2026-12-29', '7.000', '84.00', 'POS-20261229-02-0001'),
  (29, 2, 105, '2026-12-29', '13.000', '182.00', 'POS-20261229-02-0001'),
  (30, 2, 106, '2026-12-29', '5.500', '90.75', 'POS-20261229-02-0001'),
  (31, 2, 101, '2026-12-30', '9.500', '104.50', 'POS-20261230-02-0001'),
  (32, 2, 102, '2026-12-30', '15.500', '496.00', 'POS-20261230-02-0001'),
  (33, 2, 103, '2026-12-30', '27.000', '202.50', 'POS-20261230-02-0001'),
  (34, 2, 104, '2026-12-30', '6.500', '78.00', 'POS-20261230-02-0001'),
  (35, 2, 105, '2026-12-30', '11.500', '161.00', 'POS-20261230-02-0001'),
  (36, 2, 106, '2026-12-30', '4.500', '74.25', 'POS-20261230-02-0001') AS n
ON DUPLICATE KEY UPDATE store_id = n.store_id, sku_id = n.sku_id, sale_date = n.sale_date, qty_sold = n.qty_sold, sales_amount = n.sales_amount, batch_no = n.batch_no;

-- 导入异常行示例（批次 POS-20261230-01-0002）
INSERT INTO md_import_exception (exception_id, batch_no, source_row_no, error_code, error_msg, raw_payload, corrected_payload, row_status) VALUES
  (1, 'POS-20261230-01-0002', 7, 'SKU_NOT_FOUND', 'sku_code=SKU999 未匹配到 SKU', '{"storeCode":"S001","skuCode":"SKU999","saleDate":"2026-12-30","qtySold":3,"salesAmount":45.00,"sourceType":"POS"}', NULL, 'OPEN'),
  (2, 'POS-20261230-01-0002', 12, 'NEG_QTY', 'qty_sold 不能为负数', '{"storeCode":"S001","skuCode":"SKU104","saleDate":"2026-12-30","qtySold":-2,"salesAmount":-19.60,"sourceType":"POS"}', '{"storeCode":"S001","skuCode":"SKU104","saleDate":"2026-12-30","qtySold":12,"salesAmount":117.60,"sourceType":"POS"}', 'FIXED') AS n
ON DUPLICATE KEY UPDATE batch_no = n.batch_no, source_row_no = n.source_row_no, error_code = n.error_code, error_msg = n.error_msg, raw_payload = n.raw_payload, corrected_payload = n.corrected_payload, row_status = n.row_status;
