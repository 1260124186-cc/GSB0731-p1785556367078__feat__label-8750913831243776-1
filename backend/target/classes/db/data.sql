-- =====================================================
-- 橡胶出入库管理系统 初始化数据
-- =====================================================

-- 原料品类
INSERT INTO biz_material_category (category_name, category_code, parent_id, sort_order, status, remark) VALUES
('天然橡胶', 'NR', 0, 1, 1, '天然橡胶原料'),
('合成橡胶', 'SR', 0, 2, 1, '合成橡胶原料'),
('再生橡胶', 'RR', 0, 3, 1, '再生橡胶原料'),
('橡胶助剂', 'RA', 0, 4, 1, '橡胶加工助剂');

-- 原料
INSERT INTO biz_material (material_code, material_name, category_id, grade, unit, spec, min_stock, shelf_life_days, status, remark) VALUES
('NR-001', '天然橡胶SVR3L', 1, '一级', '公斤', '标准越南橡胶3L', 5000.00, 365, 1, '越南进口天然橡胶'),
('NR-002', '天然橡胶RSS3', 1, '一级', '公斤', '烟片胶3号', 3000.00, 365, 1, '泰国进口烟片胶'),
('SR-001', '丁苯橡胶SBR1502', 2, '一级', '公斤', '乳聚丁苯橡胶', 2000.00, 730, 1, '国产丁苯橡胶'),
('SR-002', '顺丁橡胶BR9000', 2, '一级', '公斤', '高顺式顺丁橡胶', 1500.00, 730, 1, '国产顺丁橡胶'),
('RA-001', '硫磺', 4, '工业级', '公斤', '橡胶硫化剂', 500.00, 1095, 1, '橡胶硫化用硫磺'),
('RA-002', '炭黑N330', 4, '一级', '公斤', '高耐磨炭黑', 1000.00, 1095, 1, '橡胶补强填料');

-- 供应商
INSERT INTO biz_supplier (supplier_code, supplier_name, contact_name, contact_phone, province, city, address, bank_name, bank_account, status, remark) VALUES
('SUP-001', '越南橡胶集团', '阮文明', '13912345678', '广东', '广州', '广州市天河区珠江新城', '中国银行', '6222021234567890123', 1, '越南天然橡胶主要供应商'),
('SUP-002', '泰国橡胶贸易公司', '李伟', '13823456789', '上海', '上海', '上海市浦东新区陆家嘴', '工商银行', '6222031234567890456', 1, '泰国橡胶进口商'),
('SUP-003', '中石化橡胶销售公司', '张强', '13734567890', '北京', '北京', '北京市朝阳区建国门外', '建设银行', '6222041234567890789', 1, '国产合成橡胶供应商'),
('SUP-004', '山东橡胶助剂厂', '王芳', '13645678901', '山东', '青岛', '青岛市黄岛区经济开发区', '农业银行', '6222051234567890012', 1, '橡胶助剂供应商');

-- 产品品类
INSERT INTO biz_product_category (category_name, category_code, parent_id, sort_order, status, remark) VALUES
('轮胎制品', 'TIRE', 0, 1, 1, '各类轮胎产品'),
('橡胶管带', 'BELT', 0, 2, 1, '橡胶管带制品'),
('橡胶密封件', 'SEAL', 0, 3, 1, '橡胶密封制品'),
('橡胶杂件', 'MISC', 0, 4, 1, '其他橡胶制品');

-- 产品
INSERT INTO biz_product (product_code, product_name, category_id, spec, unit, max_stock, status, remark) VALUES
('TIRE-001', '载重汽车轮胎12R22.5', 1, '12R22.5 18PR', '公斤', 50000.00, 1, '重型卡车轮胎'),
('TIRE-002', '轿车轮胎205/55R16', 1, '205/55R16 91V', '公斤', 30000.00, 1, '乘用车轮胎'),
('BELT-001', '输送带EP300', 2, 'EP300×1000×6+3', '公斤', 20000.00, 1, '工业输送带'),
('SEAL-001', 'O型密封圈', 3, 'φ50×3.5', '公斤', 5000.00, 1, '标准O型圈'),
('MISC-001', '橡胶减震垫', 4, '200×200×50', '公斤', 10000.00, 1, '设备减震用');

-- 客户
INSERT INTO biz_customer (customer_code, customer_name, contact_name, contact_phone, province, city, address, bank_name, bank_account, status, remark) VALUES
('CUS-001', '中国重汽集团', '刘经理', '13556789012', '山东', '济南', '济南市历城区工业北路', '中国银行', '6222061234567890345', 1, '重型卡车制造商'),
('CUS-002', '比亚迪汽车', '陈经理', '13467890123', '广东', '深圳', '深圳市坪山区比亚迪路', '招商银行', '6222071234567890678', 1, '新能源汽车制造商'),
('CUS-003', '三一重工', '赵经理', '13378901234', '湖南', '长沙', '长沙市经济开发区三一路', '建设银行', '6222081234567890901', 1, '工程机械制造商'),
('CUS-004', '徐工集团', '孙经理', '13289012345', '江苏', '徐州', '徐州市经济开发区徐工路', '工商银行', '6222091234567890234', 1, '工程机械制造商');

-- 仓库
INSERT INTO biz_warehouse (warehouse_code, warehouse_name, address, manager, phone, capacity, status, remark) VALUES
('WH-001', '原料仓库A区', '厂区东侧A栋', '李仓管', '13190123456', 100000, 1, '主要存放天然橡胶'),
('WH-002', '原料仓库B区', '厂区东侧B栋', '王仓管', '13201234567', 80000, 1, '主要存放合成橡胶'),
('WH-003', '成品仓库', '厂区西侧C栋', '张仓管', '13312345678', 150000, 1, '成品轮胎存放'),
('WH-004', '助剂仓库', '厂区北侧D栋', '赵仓管', '13423456789', 30000, 1, '橡胶助剂存放');

-- 库位
INSERT INTO biz_storage_location (warehouse_id, location_code, location_name, area, capacity, status, remark) VALUES
(1, 'A-01-01', 'A区1排1号', 'A区', 5000, 1, NULL),
(1, 'A-01-02', 'A区1排2号', 'A区', 5000, 1, NULL),
(1, 'A-02-01', 'A区2排1号', 'A区', 5000, 1, NULL),
(2, 'B-01-01', 'B区1排1号', 'B区', 4000, 1, NULL),
(2, 'B-01-02', 'B区1排2号', 'B区', 4000, 1, NULL),
(3, 'C-01-01', 'C区1排1号', 'C区', 8000, 1, NULL),
(3, 'C-01-02', 'C区1排2号', 'C区', 8000, 1, NULL);

-- 原料入库记录
INSERT INTO biz_material_entry (entry_no, material_id, batch_no, quantity, unit, unit_price, total_amount, supplier_id, origin_location, warehouse_id, storage_location, entry_date, inspection_no, inspection_result, inspector, operator_id, remark) VALUES
('RK20260201001', 1, 'NR20260201', 10000.00, '公斤', 12.50, 125000.00, 1, '越南胡志明市', 1, 'A-01-01', '2026-02-01', 'QC20260201001', '合格', '质检员小李', 1, '越南进口天然橡胶'),
('RK20260202001', 2, 'NR20260202', 8000.00, '公斤', 13.00, 104000.00, 2, '泰国曼谷', 1, 'A-01-02', '2026-02-02', 'QC20260202001', '合格', '质检员小王', 1, '泰国进口烟片胶'),
('RK20260203001', 3, 'SR20260203', 5000.00, '公斤', 11.00, 55000.00, 3, '山东淄博', 2, 'B-01-01', '2026-02-03', 'QC20260203001', '合格', '质检员小张', 1, '国产丁苯橡胶'),
('RK20260204001', 5, 'RA20260204', 1000.00, '公斤', 3.50, 3500.00, 4, '山东青岛', 4, 'D-01-01', '2026-02-04', 'QC20260204001', '合格', '质检员小赵', 1, '橡胶硫化剂');

-- 产品出库记录
INSERT INTO biz_product_outbound (outbound_no, product_id, batch_no, quantity, unit, unit_price, total_amount, customer_id, destination, warehouse_id, storage_location, outbound_date, transport_method, transporter, tracking_no, operator_id, remark) VALUES
('CK20260201001', 1, 'TIRE20260101', 2000.00, '公斤', 25.00, 50000.00, 1, '山东济南', 3, 'C-01-01', '2026-02-01', '公路', '顺丰物流', 'SF1234567890', 1, '重汽订单发货'),
('CK20260202001', 2, 'TIRE20260102', 1500.00, '公斤', 22.00, 33000.00, 2, '广东深圳', 3, 'C-01-02', '2026-02-02', '公路', '德邦物流', 'DB0987654321', 1, '比亚迪订单发货'),
('CK20260203001', 3, 'BELT20260103', 800.00, '公斤', 18.00, 14400.00, 3, '湖南长沙', 3, 'C-01-01', '2026-02-03', '公路', '中通快运', 'ZT1122334455', 1, '三一重工订单发货');

-- 库存数据
INSERT INTO biz_inventory (item_type, item_id, warehouse_id, storage_location, batch_no, quantity, avg_cost, production_date, expiry_date) VALUES
('MATERIAL', 1, 1, 'A-01-01', 'NR20260201', 10000.00, 12.50, '2026-02-01', '2027-02-01'),
('MATERIAL', 2, 1, 'A-01-02', 'NR20260202', 8000.00, 13.00, '2026-02-02', '2027-02-02'),
('MATERIAL', 3, 2, 'B-01-01', 'SR20260203', 5000.00, 11.00, '2026-02-03', '2028-02-03'),
('MATERIAL', 5, 4, 'D-01-01', 'RA20260204', 1000.00, 3.50, '2026-02-04', '2029-02-04'),
('PRODUCT', 1, 3, 'C-01-01', 'TIRE20260101', 8000.00, 20.00, '2026-01-15', NULL),
('PRODUCT', 2, 3, 'C-01-02', 'TIRE20260102', 6500.00, 18.00, '2026-01-20', NULL),
('PRODUCT', 3, 3, 'C-01-01', 'BELT20260103', 4200.00, 15.00, '2026-01-25', NULL);

-- 系统配置
INSERT INTO sys_config (config_key, config_value, config_name, config_type, remark) VALUES
('system.name', '橡胶出入库管理系统', '系统名称', 'system', '系统显示名称'),
('inventory.low_stock_alert', '1', '库存不足预警', 'inventory', '是否开启库存不足预警'),
('inventory.expiry_alert_days', '30', '过期预警天数', 'inventory', '提前多少天预警即将过期'),
('entry.auto_generate_batch', '1', '自动生成批次号', 'entry', '入库时是否自动生成批次号'),
('inventory.alert_realtime', '1', '实时预警', 'inventory', '库存变动时是否实时触发预警'),
('inventory.abnormal_ratio', '0.5', '异常异动比例阈值', 'inventory', '单次异动超过当前库存该比例判定为异常波动'),
('inventory.duplicate_window_minutes', '5', '重复操作判定窗口(分钟)', 'inventory', '相同物料/数量/业务类型在该窗口内重复出现判定为重复操作');

-- 批次档案初始化（基于现有库存与入库记录）
INSERT INTO biz_batch (batch_no, item_type, item_id, item_code, item_name, specification, supplier_id, supplier_name, warehouse_id, storage_location, production_date, expiry_date, shelf_life_days, batch_status, total_in_quantity, total_out_quantity, current_quantity, avg_cost, source_entry_id, source_entry_no, first_in_time, last_movement_time, remark)
SELECT
    i.batch_no,
    i.item_type,
    i.item_id,
    CASE WHEN i.item_type = 'MATERIAL' THEN m.material_code ELSE p.product_code END AS item_code,
    CASE WHEN i.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END AS item_name,
    CASE WHEN i.item_type = 'MATERIAL' THEN m.spec ELSE p.spec END AS specification,
    CASE WHEN i.item_type = 'MATERIAL' THEN e.supplier_id ELSE NULL END AS supplier_id,
    CASE WHEN i.item_type = 'MATERIAL' THEN s.supplier_name ELSE NULL END AS supplier_name,
    i.warehouse_id,
    i.storage_location,
    i.production_date,
    i.expiry_date,
    CASE WHEN i.item_type = 'MATERIAL' THEN m.shelf_life_days ELSE NULL END AS shelf_life_days,
    'NORMAL' AS batch_status,
    i.quantity AS total_in_quantity,
    0 AS total_out_quantity,
    i.quantity AS current_quantity,
    i.avg_cost,
    e.id AS source_entry_id,
    e.entry_no AS source_entry_no,
    i.create_time AS first_in_time,
    i.update_time AS last_movement_time,
    '系统初始化批次' AS remark
FROM biz_inventory i
LEFT JOIN biz_material m ON i.item_type = 'MATERIAL' AND i.item_id = m.id
LEFT JOIN biz_product p ON i.item_type = 'PRODUCT' AND i.item_id = p.id
LEFT JOIN biz_material_entry e ON e.batch_no = i.batch_no AND e.material_id = i.item_id AND e.deleted = 0
LEFT JOIN biz_supplier s ON e.supplier_id = s.id
WHERE i.deleted = 0 AND i.quantity > 0
ON DUPLICATE KEY UPDATE biz_batch.current_quantity = VALUES(current_quantity);

-- 库存异动流水初始化（基于已有入库记录）
INSERT INTO biz_inventory_movement (movement_no, item_type, item_id, item_code, item_name, specification, warehouse_id, warehouse_name, storage_location, batch_no, biz_type, change_type, direction, quantity, before_quantity, after_quantity, unit_price, total_amount, related_bill_type, related_bill_id, related_bill_no, operator_id, operator_name, occurrence_time, remark)
SELECT
    CONCAT('YD', DATE_FORMAT(e.entry_date, '%Y%m%d'), LPAD(e.id, 4, '0')) AS movement_no,
    'MATERIAL' AS item_type,
    e.material_id AS item_id,
    m.material_code AS item_code,
    m.material_name AS item_name,
    m.spec AS specification,
    e.warehouse_id,
    w.warehouse_name,
    e.storage_location,
    e.batch_no,
    'INBOUND' AS biz_type,
    'NORMAL' AS change_type,
    'IN' AS direction,
    e.quantity,
    0 AS before_quantity,
    e.quantity AS after_quantity,
    e.unit_price,
    e.total_amount,
    'MATERIAL_ENTRY' AS related_bill_type,
    e.id AS related_bill_id,
    e.entry_no AS related_bill_no,
    e.operator_id,
    u.real_name AS operator_name,
    e.entry_date AS occurrence_time,
    '初始化入库异动' AS remark
FROM biz_material_entry e
LEFT JOIN biz_material m ON e.material_id = m.id
LEFT JOIN biz_warehouse w ON e.warehouse_id = w.id
LEFT JOIN sys_user u ON e.operator_id = u.id
WHERE e.deleted = 0;
