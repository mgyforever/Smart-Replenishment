-- 演示数据：5 家门店、12 种食材、4 家供应商，以及相对“今天”的近 14 日销量。
-- 执行前请先运行 schema.sql；重复执行本脚本前同样需要重新运行 schema.sql。
USE chainfresh_replenish;
SET NAMES utf8mb4;

INSERT INTO store (id, code, name, region, address, manager_name, phone, is_active) VALUES
(1, 'SH-JA', '上海静安旗舰店', '华东-上海', '上海市静安区南京西路1266号', '张伟', '021-55501001', 1),
(2, 'SH-XH', '上海徐汇店', '华东-上海', '上海市徐汇区漕溪北路88号', '李娜', '021-55501002', 1),
(3, 'HZ-XH', '杭州西湖店', '华东-浙江', '杭州市西湖区延安路520号', '王芳', '0571-55501003', 1),
(4, 'SZ-YQ', '苏州园区店', '华东-江苏', '苏州市工业园区苏州大道东266号', '陈晨', '0512-55501004', 1),
(5, 'NJ-XJ', '南京新街口店', '华东-江苏', '南京市秦淮区中山南路88号', '刘洋', '025-55501005', 1);

INSERT INTO supplier (id, name, contact_name, phone, lead_time_days, is_active) VALUES
(1, '鲜源食材供应链', '周敏', '021-55502001', 2, 1),
(2, '华东冷链物流', '赵磊', '021-55502002', 3, 1),
(3, '绿田蔬果基地', '孙丽', '0512-55502003', 1, 1),
(4, '丰味调味品商行', '钱进', '021-55502004', 4, 1);

INSERT INTO ingredient (id, sku_code, name, category, unit, shelf_life_days, storage_type, description, is_active) VALUES
(1, 'VEG-001', '西兰花', '蔬菜', '千克', 5, 'CHILLED', '净菜，到货后冷藏保存', 1),
(2, 'VEG-002', '生菜', '蔬菜', '千克', 4, 'CHILLED', '叶菜，按日配送', 1),
(3, 'VEG-003', '番茄', '蔬菜', '千克', 7, 'CHILLED', '中等果，冷藏保存', 1),
(4, 'VEG-004', '土豆', '蔬菜', '千克', 20, 'AMBIENT', '黄心土豆，阴凉干燥处存放', 1),
(5, 'MEAT-001', '鸡腿肉', '肉禽', '千克', 6, 'CHILLED', '去骨腿肉，冷链配送', 1),
(6, 'MEAT-002', '牛肉片', '肉禽', '千克', 8, 'FROZEN', '-18℃以下冷冻保存', 1),
(7, 'MEAT-003', '猪肉片', '肉禽', '千克', 7, 'CHILLED', '冷鲜肉片，冷链配送', 1),
(8, 'GRAIN-001', '大米', '米面粮油', '千克', 180, 'AMBIENT', '长粒香米，25千克/袋', 1),
(9, 'GRAIN-002', '面粉', '米面粮油', '千克', 120, 'AMBIENT', '中筋面粉，25千克/袋', 1),
(10, 'SEAS-001', '生抽', '调味品', '升', 365, 'AMBIENT', '酿造生抽，12升/箱', 1),
(11, 'BEV-001', '全脂牛奶', '乳制品', '升', 10, 'CHILLED', '冷藏牛奶，12升/箱', 1),
(12, 'FROZ-001', '冷冻薯条', '冷冻食材', '千克', 270, 'FROZEN', '-18℃以下冷冻保存，10千克/箱', 1);

INSERT INTO ingredient_supply_term (ingredient_id, supplier_id, box_spec, moq_boxes, lead_time_days, unit_price, is_active) VALUES
(1, 3, 5.00, 1, 1, 8.50, 1),
(2, 3, 5.00, 1, 1, 6.80, 1),
(3, 3, 8.00, 1, 1, 5.60, 1),
(4, 3, 10.00, 1, 1, 4.50, 1),
(5, 1, 6.00, 1, 2, 36.00, 1),
(6, 2, 5.00, 2, 3, 68.00, 1),
(7, 1, 5.00, 1, 2, 42.00, 1),
(8, 1, 25.00, 2, 2, 148.00, 1),
(9, 1, 25.00, 1, 2, 112.00, 1),
(10, 4, 12.00, 1, 4, 96.00, 1),
(11, 2, 12.00, 1, 3, 88.00, 1),
(12, 2, 10.00, 1, 3, 58.00, 1);

-- BCrypt 哈希在生成初始化脚本时替换占位符；三组演示密码见 README。
INSERT INTO sys_user (id, username, password_hash, display_name, role, store_id, enabled) VALUES
(1, 'admin', '$2a$10$aKR268F7teTMibon8LXSPOcvrOYpwlusHIep0eDcVr.4Jq3dHwWr6', '林知夏', 'ADMIN', NULL, 1),
(2, 'supervisor', '$2a$10$BTm74VrodHjj2ectOfsA6u17t9ABFnDTulrZEFupLAJq5ZzlaHkym', '顾清和', 'SUPERVISOR', NULL, 1),
(3, 'manager1', '$2a$10$OiwTKDRYxQiaFpYEhXEh.OS1mpYpad7FUDW1x8dgZBlCF7s2pcGp6', '张伟', 'MANAGER', 1, 1),
(4, 'manager2', '$2a$10$CnD2hYrDc5op.P6aOwRpCe1FJFu3XEPxBFk8dO1SJ4DRKtk8bvNze', '陈晨', 'MANAGER', 4, 1);

-- 全部 60 个门店×食材组合的库存快照。部分组合故意低于安全库存，便于看板演示。
INSERT INTO inventory (store_id, ingredient_id, on_hand_qty, in_transit_qty, safety_stock_qty)
SELECT s.id, i.id,
       CASE WHEN MOD(s.id + i.id, 6) = 0
            THEN ROUND(3.50 + s.id * 0.50, 2)
            ELSE ROUND(10 + MOD(s.id * 7 + i.id * 11, 40), 2) END,
       CASE WHEN MOD(s.id + i.id, 4) = 0
            THEN 0
            ELSE ROUND(MOD(s.id * 2 + i.id * 3, 5) * 2, 2) END,
       ROUND(6 + MOD(s.id * 3 + i.id * 5, 18), 2)
FROM store s CROSS JOIN ingredient i;

-- 近 14 个自然日的日销量（D-14 至 D-1），按门店规模、食材和轻微日波动生成。
-- 少数组合最近 7 天只有 1 天或 4 天记录，用于展示 LOW / MEDIUM 置信度。
INSERT INTO sales_daily (store_id, ingredient_id, biz_date, qty)
SELECT s.id, i.id, DATE_SUB(CURDATE(), INTERVAL d.n DAY),
       ROUND(
           (CASE i.id
                WHEN 1 THEN 12.00 WHEN 2 THEN 9.00 WHEN 3 THEN 11.00 WHEN 4 THEN 15.00
                WHEN 5 THEN 18.00 WHEN 6 THEN 10.00 WHEN 7 THEN 14.00 WHEN 8 THEN 30.00
                WHEN 9 THEN 16.00 WHEN 10 THEN 4.00 WHEN 11 THEN 22.00 WHEN 12 THEN 17.00
            END)
           * (CASE s.id
                  WHEN 1 THEN 1.00 WHEN 2 THEN 0.88 WHEN 3 THEN 0.92 WHEN 4 THEN 0.80 WHEN 5 THEN 0.85
              END)
           * (0.90 + 0.04 * MOD(d.n + s.id + i.id, 6)), 2)
FROM store s
CROSS JOIN ingredient i
CROSS JOIN (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
    UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14
) d
WHERE NOT (
    (MOD(s.id + i.id, 9) = 0 AND d.n IN (1, 2, 3, 4, 5, 7))
    OR (MOD(s.id * 2 + i.id, 11) = 0 AND d.n IN (1, 3, 5))
);
