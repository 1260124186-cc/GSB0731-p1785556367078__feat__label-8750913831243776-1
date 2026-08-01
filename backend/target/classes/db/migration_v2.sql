-- =====================================================
-- 橡胶出入库管理系统 迁移脚本 v2
-- 适用：已部署（已有数据卷）的环境手动执行
-- 内容：库存预警增强字段、预警处理记录表、库存异动流水表、权限点、历史流水回填
-- 幂等：可安全重复执行（MySQL 8.0 不支持 ADD COLUMN IF NOT EXISTS，改用信息模式判断）
-- 执行：mysql -uroot -proot rubber_inventory < migration_v2.sql
-- =====================================================

USE rubber_inventory;

-- -----------------------------------------------------
-- 1) 库存预警表 biz_inventory_alert 增列（幂等）
-- -----------------------------------------------------
DROP PROCEDURE IF EXISTS add_column_if_not_exists;
DELIMITER $$
CREATE PROCEDURE add_column_if_not_exists(
    IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl VARCHAR(1024))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', tbl, '` ADD COLUMN ', ddl);
        PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
    END IF;
END $$
DELIMITER ;

CALL add_column_if_not_exists('biz_inventory_alert', 'warehouse_id', "warehouse_id BIGINT COMMENT '仓库ID'");
CALL add_column_if_not_exists('biz_inventory_alert', 'batch_no', "batch_no VARCHAR(50) COMMENT '批次号'");
CALL add_column_if_not_exists('biz_inventory_alert', 'alert_source', "alert_source VARCHAR(20) DEFAULT 'SCHEDULED' COMMENT '预警来源：SCHEDULED-定时扫描，REALTIME-实时触发，MANUAL-手工'");
CALL add_column_if_not_exists('biz_inventory_alert', 'alert_level', "alert_level VARCHAR(20) DEFAULT 'WARNING' COMMENT '预警级别：INFO-提示，WARNING-警告，CRITICAL-严重'");
CALL add_column_if_not_exists('biz_inventory_alert', 'trigger_condition', "trigger_condition VARCHAR(500) COMMENT '触发条件'");
CALL add_column_if_not_exists('biz_inventory_alert', 'current_stock', "current_stock DECIMAL(15,2) COMMENT '触发时当前库存快照'");
CALL add_column_if_not_exists('biz_inventory_alert', 'threshold', "threshold DECIMAL(15,2) COMMENT '触发时阈值快照'");
CALL add_column_if_not_exists('biz_inventory_alert', 'handle_status', "handle_status VARCHAR(20) DEFAULT 'PENDING' COMMENT '处理状态：PENDING-待处理，PROCESSING-处理中，RESOLVED-已处理，IGNORED-已忽略'");

DROP PROCEDURE IF EXISTS add_index_if_not_exists;
DELIMITER $$
CREATE PROCEDURE add_index_if_not_exists(
    IN tbl VARCHAR(64), IN idx VARCHAR(64), IN cols VARCHAR(256))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND INDEX_NAME = idx
    ) THEN
        SET @sql = CONCAT('ALTER TABLE `', tbl, '` ADD INDEX ', idx, ' (', cols, ')');
        PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
    END IF;
END $$
DELIMITER ;

CALL add_index_if_not_exists('biz_inventory_alert', 'idx_handle_status', 'handle_status');

-- 存量预警：按 is_handled 回填 handle_status
UPDATE biz_inventory_alert SET handle_status = 'RESOLVED' WHERE is_handled = 1 AND (handle_status IS NULL OR handle_status = 'PENDING');
UPDATE biz_inventory_alert SET handle_status = 'PENDING' WHERE is_handled = 0 AND handle_status IS NULL;

DROP PROCEDURE IF EXISTS add_column_if_not_exists;
DROP PROCEDURE IF EXISTS add_index_if_not_exists;

-- -----------------------------------------------------
-- 2) 预警处理记录表
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS biz_inventory_alert_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    alert_id BIGINT NOT NULL COMMENT '预警ID',
    action VARCHAR(20) NOT NULL COMMENT '处理动作：PROCESSING-开始处理，RESOLVED-处理完成，IGNORED-忽略，REOPEN-重新打开',
    from_status VARCHAR(20) COMMENT '原处理状态',
    to_status VARCHAR(20) COMMENT '新处理状态',
    handler_id BIGINT COMMENT '处理人ID',
    handle_remark VARCHAR(500) COMMENT '处理备注',
    handle_time DATETIME NOT NULL COMMENT '处理时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_alert_id (alert_id),
    INDEX idx_handle_time (handle_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存预警处理记录表';

-- -----------------------------------------------------
-- 3) 库存异动流水表
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS biz_inventory_movement (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    movement_no VARCHAR(50) NOT NULL COMMENT '异动单号',
    item_type VARCHAR(20) NOT NULL COMMENT '物料类型：MATERIAL-原料，PRODUCT-产品',
    item_id BIGINT NOT NULL COMMENT '物料ID',
    warehouse_id BIGINT COMMENT '仓库ID',
    storage_location VARCHAR(50) COMMENT '库位编号',
    batch_no VARCHAR(50) COMMENT '批次号',
    movement_type VARCHAR(20) NOT NULL COMMENT '异动类型：ENTRY-入库，OUTBOUND-出库，ADJUST-人工调整，CHECK_DIFF-盘点差异',
    direction VARCHAR(10) NOT NULL COMMENT '异动方向：IN-增加，OUT-减少',
    quantity DECIMAL(15,2) NOT NULL COMMENT '变化数量（绝对值）',
    before_quantity DECIMAL(15,2) COMMENT '变化前数量',
    after_quantity DECIMAL(15,2) COMMENT '变化后数量',
    unit_price DECIMAL(15,4) COMMENT '单价',
    source_type VARCHAR(20) COMMENT '来源单据类型：ENTRY-入库单，OUTBOUND-出库单，ADJUST-调整，CHECK-盘点',
    source_id BIGINT COMMENT '来源单据ID',
    source_no VARCHAR(50) COMMENT '来源单据号',
    anomaly_type VARCHAR(30) DEFAULT 'NORMAL' COMMENT '异常标记：NORMAL-正常，ABNORMAL_FLUCTUATION-异常波动，DUPLICATE_OP-重复操作',
    operator_id BIGINT COMMENT '操作人ID',
    movement_time DATETIME NOT NULL COMMENT '异动时间',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_item (item_type, item_id),
    INDEX idx_batch_no (batch_no),
    INDEX idx_warehouse_id (warehouse_id),
    INDEX idx_movement_time (movement_time),
    INDEX idx_movement_type (movement_type),
    INDEX idx_source (source_type, source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存异动流水表';

-- -----------------------------------------------------
-- 4) 历史入库/出库记录回填异动流水（按 source_type+source_id 去重，可重复执行）
-- -----------------------------------------------------
INSERT INTO biz_inventory_movement
    (movement_no, item_type, item_id, warehouse_id, storage_location, batch_no,
     movement_type, direction, quantity, before_quantity, after_quantity, unit_price,
     source_type, source_id, source_no, anomaly_type, operator_id, movement_time, remark)
SELECT CONCAT('MV', e.entry_no), 'MATERIAL', e.material_id, e.warehouse_id, e.storage_location, e.batch_no,
       'ENTRY', 'IN', e.quantity, NULL, NULL, e.unit_price,
       'ENTRY', e.id, e.entry_no, 'NORMAL', e.operator_id, e.entry_date, '历史入库回填'
FROM biz_material_entry e
WHERE e.deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM biz_inventory_movement m
      WHERE m.source_type = 'ENTRY' AND m.source_id = e.id AND m.deleted = 0
  );

INSERT INTO biz_inventory_movement
    (movement_no, item_type, item_id, warehouse_id, storage_location, batch_no,
     movement_type, direction, quantity, before_quantity, after_quantity, unit_price,
     source_type, source_id, source_no, anomaly_type, operator_id, movement_time, remark)
SELECT CONCAT('MV', o.outbound_no), 'PRODUCT', o.product_id, o.warehouse_id, o.storage_location, o.batch_no,
       'OUTBOUND', 'OUT', o.quantity, NULL, NULL, o.unit_price,
       'OUTBOUND', o.id, o.outbound_no, 'NORMAL', o.operator_id, o.outbound_date, '历史出库回填'
FROM biz_product_outbound o
WHERE o.deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM biz_inventory_movement m
      WHERE m.source_type = 'OUTBOUND' AND m.source_id = o.id AND m.deleted = 0
  );
