-- =====================================================
-- 橡胶出入库管理系统 v1.1 升级脚本（库存预警增强 / 批次追踪 / 库存异动分析）
-- 适用于已按旧版 schema.sql 初始化过的数据库，全新部署无需执行
-- 注意：本脚本仅可执行一次，重复执行会因字段已存在而报错
-- =====================================================

USE rubber_inventory;

-- 库存表：批次状态
ALTER TABLE biz_inventory
    ADD COLUMN batch_status VARCHAR(20) DEFAULT 'NORMAL' COMMENT '批次状态：NORMAL-正常，FROZEN-冻结' AFTER batch_no;

-- 库存预警表：级别 / 来源 / 触发条件 / 当前库存 / 阈值
ALTER TABLE biz_inventory_alert
    ADD COLUMN alert_level VARCHAR(20) DEFAULT 'MEDIUM' COMMENT '预警级别：HIGH-高，MEDIUM-中，LOW-低' AFTER alert_type,
    ADD COLUMN alert_source VARCHAR(20) DEFAULT 'SCHEDULED' COMMENT '预警来源：SCHEDULED-定时检测，REALTIME-实时触发，MANUAL-手动检测' AFTER alert_level,
    ADD COLUMN trigger_condition VARCHAR(200) COMMENT '触发条件' AFTER alert_source,
    ADD COLUMN current_quantity DECIMAL(15,2) COMMENT '触发时当前库存' AFTER trigger_condition,
    ADD COLUMN threshold_value DECIMAL(15,2) COMMENT '触发阈值' AFTER current_quantity,
    ADD INDEX idx_alert_level (alert_level);

-- 库存异动表
CREATE TABLE IF NOT EXISTS biz_inventory_transaction (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    item_type VARCHAR(20) NOT NULL COMMENT '物料类型：MATERIAL-原料，PRODUCT-产品',
    item_id BIGINT NOT NULL COMMENT '物料ID',
    warehouse_id BIGINT COMMENT '仓库ID',
    storage_location VARCHAR(50) COMMENT '库位编号',
    batch_no VARCHAR(50) COMMENT '批次号',
    change_type VARCHAR(20) NOT NULL COMMENT '异动类型：IN-入库，OUT-出库，ADJUST-人工调整',
    biz_type VARCHAR(30) NOT NULL COMMENT '库存来源：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，MANUAL_ADJUST-手动调整',
    biz_id BIGINT COMMENT '来源单据ID',
    biz_no VARCHAR(50) COMMENT '来源单据号',
    change_quantity DECIMAL(15,2) NOT NULL COMMENT '变动数量（IN/OUT为正数；ADJUST带符号：正-增，负-减）',
    before_quantity DECIMAL(15,2) COMMENT '变动前数量（同批次）',
    after_quantity DECIMAL(15,2) COMMENT '变动后数量（同批次）',
    anomaly_type VARCHAR(20) DEFAULT 'NORMAL' COMMENT '异常类型：NORMAL-正常出入库，MANUAL_ADJUST-人工调整，ABNORMAL-异常波动，REPEAT-重复操作',
    unit VARCHAR(20) COMMENT '单位',
    operator_id BIGINT COMMENT '操作人ID',
    remark VARCHAR(500) COMMENT '备注',
    trans_time DATETIME NOT NULL COMMENT '异动时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_item (item_type, item_id),
    INDEX idx_batch_no (batch_no),
    INDEX idx_warehouse_id (warehouse_id),
    INDEX idx_change_type (change_type),
    INDEX idx_anomaly_type (anomaly_type),
    INDEX idx_biz (biz_type, biz_no),
    INDEX idx_trans_time (trans_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存异动表';

-- 库存预警处理记录表
CREATE TABLE IF NOT EXISTS biz_inventory_alert_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    alert_id BIGINT NOT NULL COMMENT '预警ID',
    handler_id BIGINT COMMENT '处理人ID',
    handle_remark VARCHAR(500) COMMENT '处理备注',
    handle_time DATETIME NOT NULL COMMENT '处理时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_alert_id (alert_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存预警处理记录表';
