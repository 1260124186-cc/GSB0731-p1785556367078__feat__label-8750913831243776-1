-- =====================================================
-- 橡胶出入库管理系统 v1.2 升级脚本（预警按仓库和批次落库）
-- 适用于已按 v1.1 结构初始化的数据库，仅可执行一次
-- =====================================================

USE rubber_inventory;

-- 库存预警表：仓库 + 批次
ALTER TABLE biz_inventory_alert
    ADD COLUMN warehouse_id BIGINT COMMENT '仓库ID（低库存/超限按仓库生成，临期取批次所在仓库）' AFTER item_id,
    ADD COLUMN batch_no VARCHAR(50) COMMENT '批次号（临期预警按批次生成）' AFTER warehouse_id,
    ADD INDEX idx_warehouse_id (warehouse_id),
    ADD INDEX idx_batch_no (batch_no);
