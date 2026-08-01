-- =====================================================
-- 橡胶出入库管理系统 数据库建表脚本
-- 数据库: MySQL 8.0+
-- 字符集: utf8mb4
-- =====================================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- 创建数据库
CREATE DATABASE IF NOT EXISTS rubber_inventory DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE rubber_inventory;

-- =====================================================
-- 系统管理模块
-- =====================================================

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) COMMENT '真实姓名',
    phone VARCHAR(20) COMMENT '手机号',
    email VARCHAR(100) COMMENT '邮箱',
    avatar VARCHAR(255) COMMENT '头像URL',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
    UNIQUE KEY uk_username (username, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    role_code VARCHAR(50) NOT NULL COMMENT '角色编码',
    description VARCHAR(200) COMMENT '描述',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    sort_order INT DEFAULT 0 COMMENT '排序',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_role_code (role_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 权限表
CREATE TABLE IF NOT EXISTS sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    permission_name VARCHAR(50) NOT NULL COMMENT '权限名称',
    permission_code VARCHAR(100) NOT NULL COMMENT '权限编码',
    parent_id BIGINT DEFAULT 0 COMMENT '父级ID',
    type TINYINT DEFAULT 1 COMMENT '类型：1-目录，2-菜单，3-按钮',
    path VARCHAR(200) COMMENT '路由路径',
    component VARCHAR(200) COMMENT '组件路径',
    icon VARCHAR(50) COMMENT '图标',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 角色权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    UNIQUE KEY uk_role_permission (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- 操作日志表
CREATE TABLE IF NOT EXISTS sys_operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT COMMENT '用户ID',
    module VARCHAR(50) COMMENT '模块名称',
    operation VARCHAR(100) COMMENT '操作说明',
    method VARCHAR(200) COMMENT '方法名',
    params TEXT COMMENT '请求参数',
    ip VARCHAR(50) COMMENT 'IP地址',
    cost_time BIGINT COMMENT '耗时(毫秒)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- 系统配置表
CREATE TABLE IF NOT EXISTS sys_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    config_key VARCHAR(100) NOT NULL COMMENT '参数键',
    config_value VARCHAR(500) COMMENT '参数值',
    config_name VARCHAR(100) COMMENT '参数名称',
    config_type VARCHAR(50) COMMENT '参数类型',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_config_key (config_key, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- =====================================================
-- 基础数据模块
-- =====================================================

-- 原料品类表
CREATE TABLE IF NOT EXISTS biz_material_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    category_name VARCHAR(50) NOT NULL COMMENT '品类名称',
    category_code VARCHAR(50) COMMENT '品类编码',
    parent_id BIGINT DEFAULT 0 COMMENT '父级ID',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原料品类表';

-- 原料表
CREATE TABLE IF NOT EXISTS biz_material (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    material_code VARCHAR(50) NOT NULL COMMENT '原料编号',
    material_name VARCHAR(100) NOT NULL COMMENT '原料名称',
    category_id BIGINT COMMENT '品类ID',
    grade VARCHAR(50) COMMENT '等级',
    unit VARCHAR(20) DEFAULT '公斤' COMMENT '单位',
    spec VARCHAR(200) COMMENT '规格',
    min_stock DECIMAL(15,2) COMMENT '最低库存警戒线',
    shelf_life_days INT COMMENT '保质期天数',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_material_code (material_code, deleted),
    INDEX idx_category_id (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原料表';

-- 供应商表
CREATE TABLE IF NOT EXISTS biz_supplier (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    supplier_code VARCHAR(50) NOT NULL COMMENT '供应商编号',
    supplier_name VARCHAR(100) NOT NULL COMMENT '供应商名称',
    contact_name VARCHAR(50) COMMENT '联系人',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    province VARCHAR(50) COMMENT '省份',
    city VARCHAR(50) COMMENT '城市',
    address VARCHAR(255) COMMENT '详细地址',
    bank_name VARCHAR(100) COMMENT '开户银行',
    bank_account VARCHAR(50) COMMENT '银行账号',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_supplier_code (supplier_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商表';

-- 产品品类表
CREATE TABLE IF NOT EXISTS biz_product_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    category_name VARCHAR(50) NOT NULL COMMENT '品类名称',
    category_code VARCHAR(50) COMMENT '品类编码',
    parent_id BIGINT DEFAULT 0 COMMENT '父级ID',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品品类表';

-- 产品表
CREATE TABLE IF NOT EXISTS biz_product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    product_code VARCHAR(50) NOT NULL COMMENT '产品编号',
    product_name VARCHAR(100) NOT NULL COMMENT '产品名称',
    category_id BIGINT COMMENT '品类ID',
    spec VARCHAR(200) COMMENT '规格',
    unit VARCHAR(20) DEFAULT '公斤' COMMENT '单位',
    max_stock DECIMAL(15,2) COMMENT '最高库存限额',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_product_code (product_code, deleted),
    INDEX idx_category_id (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品表';

-- 客户表
CREATE TABLE IF NOT EXISTS biz_customer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    customer_code VARCHAR(50) NOT NULL COMMENT '客户编号',
    customer_name VARCHAR(100) NOT NULL COMMENT '客户名称',
    contact_name VARCHAR(50) COMMENT '联系人',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    province VARCHAR(50) COMMENT '省份',
    city VARCHAR(50) COMMENT '城市',
    address VARCHAR(255) COMMENT '详细地址',
    bank_name VARCHAR(100) COMMENT '开户银行',
    bank_account VARCHAR(50) COMMENT '银行账号',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_customer_code (customer_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户表';

-- 仓库表
CREATE TABLE IF NOT EXISTS biz_warehouse (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    warehouse_code VARCHAR(50) NOT NULL COMMENT '仓库编号',
    warehouse_name VARCHAR(100) NOT NULL COMMENT '仓库名称',
    address VARCHAR(255) COMMENT '地址',
    manager VARCHAR(50) COMMENT '负责人',
    phone VARCHAR(20) COMMENT '联系电话',
    capacity INT COMMENT '容量',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_warehouse_code (warehouse_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库表';

-- 库位表
CREATE TABLE IF NOT EXISTS biz_storage_location (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    location_code VARCHAR(50) NOT NULL COMMENT '库位编号',
    location_name VARCHAR(100) COMMENT '库位名称',
    area VARCHAR(50) COMMENT '区域',
    capacity INT COMMENT '容量',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_warehouse_id (warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库位表';

-- =====================================================
-- 业务模块
-- =====================================================

-- 原料入库表
CREATE TABLE IF NOT EXISTS biz_material_entry (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    entry_no VARCHAR(50) NOT NULL COMMENT '入库单号',
    material_id BIGINT NOT NULL COMMENT '原料ID',
    batch_no VARCHAR(50) NOT NULL COMMENT '批次号',
    quantity DECIMAL(15,2) NOT NULL COMMENT '数量',
    unit VARCHAR(20) NOT NULL COMMENT '单位',
    unit_price DECIMAL(15,4) NOT NULL COMMENT '单价',
    total_amount DECIMAL(15,2) NOT NULL COMMENT '总金额',
    supplier_id BIGINT NOT NULL COMMENT '供应商ID',
    origin_location VARCHAR(100) COMMENT '来源地',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    storage_location VARCHAR(50) COMMENT '库位编号',
    entry_date DATE NOT NULL COMMENT '入库日期',
    inspection_no VARCHAR(50) COMMENT '检验报告编号',
    inspection_result VARCHAR(50) COMMENT '检验结果',
    inspector VARCHAR(50) COMMENT '检验员',
    operator_id BIGINT COMMENT '操作人ID',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_entry_no (entry_no, deleted),
    INDEX idx_material_id (material_id),
    INDEX idx_supplier_id (supplier_id),
    INDEX idx_entry_date (entry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原料入库表';

-- 产品出库表
CREATE TABLE IF NOT EXISTS biz_product_outbound (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    outbound_no VARCHAR(50) NOT NULL COMMENT '出库单号',
    product_id BIGINT NOT NULL COMMENT '产品ID',
    batch_no VARCHAR(50) NOT NULL COMMENT '批次号',
    quantity DECIMAL(15,2) NOT NULL COMMENT '数量',
    unit VARCHAR(20) NOT NULL COMMENT '单位',
    unit_price DECIMAL(15,4) NOT NULL COMMENT '单价',
    total_amount DECIMAL(15,2) NOT NULL COMMENT '总金额',
    customer_id BIGINT NOT NULL COMMENT '客户ID',
    destination VARCHAR(100) COMMENT '发出地',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    storage_location VARCHAR(50) COMMENT '库位编号',
    outbound_date DATE NOT NULL COMMENT '出库日期',
    transport_method VARCHAR(50) COMMENT '运输方式',
    transporter VARCHAR(100) COMMENT '承运商',
    tracking_no VARCHAR(50) COMMENT '运单号',
    operator_id BIGINT COMMENT '操作人ID',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_outbound_no (outbound_no, deleted),
    INDEX idx_product_id (product_id),
    INDEX idx_customer_id (customer_id),
    INDEX idx_outbound_date (outbound_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品出库表';

-- 库存表
CREATE TABLE IF NOT EXISTS biz_inventory (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    item_type VARCHAR(20) NOT NULL COMMENT '物料类型：MATERIAL-原料，PRODUCT-产品',
    item_id BIGINT NOT NULL COMMENT '物料ID',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    storage_location VARCHAR(50) COMMENT '库位编号',
    batch_no VARCHAR(50) NOT NULL COMMENT '批次号',
    quantity DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '库存数量',
    avg_cost DECIMAL(15,4) DEFAULT 0 COMMENT '平均成本',
    production_date DATE COMMENT '生产日期',
    expiry_date DATE COMMENT '过期日期',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_item (item_type, item_id),
    INDEX idx_warehouse_id (warehouse_id),
    INDEX idx_batch_no (batch_no),
    INDEX idx_expiry_date (expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存表';

-- 库存预警表
CREATE TABLE IF NOT EXISTS biz_inventory_alert (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    inventory_id BIGINT COMMENT '库存ID',
    item_type VARCHAR(20) COMMENT '物料类型：MATERIAL-原料，PRODUCT-产品',
    item_id BIGINT COMMENT '物料ID',
    warehouse_id BIGINT COMMENT '仓库ID',
    batch_no VARCHAR(50) COMMENT '批次号',
    alert_type VARCHAR(50) NOT NULL COMMENT '预警类型：LOW_STOCK-库存不足，OVER_STOCK-库存超限，EXPIRING-即将过期，ABNORMAL_MOVEMENT-异常异动',
    alert_level VARCHAR(20) NOT NULL DEFAULT 'WARNING' COMMENT '预警级别：INFO-提示，WARNING-警告，CRITICAL-严重',
    alert_message VARCHAR(500) COMMENT '预警消息',
    threshold_value DECIMAL(15,2) COMMENT '触发阈值快照',
    current_quantity DECIMAL(15,2) COMMENT '触发时库存数量',
    source VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED' COMMENT '预警来源：SCHEDULED-定时巡检，MANUAL-手动触发，STOCK_CHANGE-库存变动，THRESHOLD_CHANGE-阈值变更',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '处理状态：PENDING-待处理，PROCESSING-处理中，RESOLVED-已解决，IGNORED-已忽略',
    is_handled TINYINT DEFAULT 0 COMMENT '是否已处理：0-未处理，1-已处理（兼容旧字段，与status同步）',
    alert_time DATETIME NOT NULL COMMENT '预警时间',
    handler_id BIGINT COMMENT '处理人ID',
    handler_name VARCHAR(50) COMMENT '处理人姓名',
    handle_time DATETIME COMMENT '处理时间',
    handle_remark VARCHAR(500) COMMENT '处理备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_alert_type (alert_type),
    INDEX idx_alert_level (alert_level),
    INDEX idx_status (status),
    INDEX idx_is_handled (is_handled),
    INDEX idx_alert_time (alert_time),
    INDEX idx_item (item_type, item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存预警表';

-- 库存盘点表
CREATE TABLE IF NOT EXISTS biz_inventory_check (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    check_no VARCHAR(50) NOT NULL COMMENT '盘点单号',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    check_date DATE NOT NULL COMMENT '盘点日期',
    check_status VARCHAR(20) DEFAULT 'IN_PROGRESS' COMMENT '盘点状态：IN_PROGRESS-进行中，COMPLETED-已完成',
    checker VARCHAR(50) COMMENT '盘点人',
    operator_id BIGINT COMMENT '操作人ID',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_check_no (check_no, deleted),
    INDEX idx_warehouse_id (warehouse_id),
    INDEX idx_check_date (check_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存盘点表';

-- 库存盘点明细表
CREATE TABLE IF NOT EXISTS biz_inventory_check_detail (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    check_id BIGINT NOT NULL COMMENT '盘点ID',
    inventory_id BIGINT COMMENT '库存ID',
    item_type VARCHAR(20) COMMENT '物料类型',
    item_id BIGINT COMMENT '物料ID',
    batch_no VARCHAR(50) COMMENT '批次号',
    book_quantity DECIMAL(15,2) COMMENT '账面数量',
    actual_quantity DECIMAL(15,2) COMMENT '实盘数量',
    difference_quantity DECIMAL(15,2) COMMENT '差异数量',
    difference_reason VARCHAR(500) COMMENT '差异原因',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_check_id (check_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存盘点明细表';

-- 批次档案表
CREATE TABLE IF NOT EXISTS biz_batch (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    batch_no VARCHAR(50) NOT NULL COMMENT '批次号',
    item_type VARCHAR(20) NOT NULL COMMENT '物料类型：MATERIAL-原料，PRODUCT-产品',
    item_id BIGINT NOT NULL COMMENT '物料ID',
    item_code VARCHAR(50) COMMENT '物料编号（冗余）',
    item_name VARCHAR(100) COMMENT '物料名称（冗余）',
    specification VARCHAR(200) COMMENT '规格',
    supplier_id BIGINT COMMENT '供应商ID（原料批次）',
    supplier_name VARCHAR(100) COMMENT '供应商名称（冗余）',
    warehouse_id BIGINT COMMENT '入库仓库ID',
    storage_location VARCHAR(50) COMMENT '库位编号',
    production_date DATE COMMENT '生产日期',
    expiry_date DATE COMMENT '过期日期',
    shelf_life_days INT COMMENT '保质期天数',
    batch_status VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '批次状态：NORMAL-正常，CONSUMED-已耗尽，EXPIRED-已过期，FROZEN-冻结',
    total_in_quantity DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '累计入库数量',
    total_out_quantity DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '累计出库数量',
    current_quantity DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '当前结存数量',
    avg_cost DECIMAL(15,4) DEFAULT 0 COMMENT '平均成本',
    source_entry_id BIGINT COMMENT '来源入库单ID',
    source_entry_no VARCHAR(50) COMMENT '来源入库单号',
    first_in_time DATETIME COMMENT '首次入库时间',
    last_movement_time DATETIME COMMENT '最后异动时间',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_batch_item (batch_no, item_type, item_id, deleted),
    INDEX idx_item (item_type, item_id),
    INDEX idx_batch_status (batch_status),
    INDEX idx_expiry_date (expiry_date),
    INDEX idx_supplier_id (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批次档案表';

-- 库存异动流水表
CREATE TABLE IF NOT EXISTS biz_inventory_movement (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    movement_no VARCHAR(50) NOT NULL COMMENT '异动单号',
    item_type VARCHAR(20) NOT NULL COMMENT '物料类型：MATERIAL-原料，PRODUCT-产品',
    item_id BIGINT NOT NULL COMMENT '物料ID',
    item_code VARCHAR(50) COMMENT '物料编号（冗余）',
    item_name VARCHAR(100) COMMENT '物料名称（冗余）',
    specification VARCHAR(200) COMMENT '规格',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    warehouse_name VARCHAR(100) COMMENT '仓库名称（冗余）',
    storage_location VARCHAR(50) COMMENT '库位编号',
    batch_no VARCHAR(50) NOT NULL COMMENT '批次号',
    biz_type VARCHAR(20) NOT NULL COMMENT '业务类型：INBOUND-入库，OUTBOUND-出库，ADJUST-库存调整，CHECK-盘点差异',
    change_type VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '异动性质：NORMAL-正常，MANUAL-人工调整，ABNORMAL-异常波动，DUPLICATE-重复操作',
    direction VARCHAR(10) NOT NULL COMMENT '方向：IN-入库增加，OUT-出库减少',
    quantity DECIMAL(15,2) NOT NULL COMMENT '变动数量（正数）',
    before_quantity DECIMAL(15,2) COMMENT '变动前库存',
    after_quantity DECIMAL(15,2) COMMENT '变动后库存',
    unit_price DECIMAL(15,4) COMMENT '单价',
    total_amount DECIMAL(15,2) COMMENT '金额',
    related_bill_type VARCHAR(20) COMMENT '关联单据类型：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，INVENTORY_CHECK-盘点单，INVENTORY_ADJUST-手动调整',
    related_bill_id BIGINT COMMENT '关联单据ID',
    related_bill_no VARCHAR(50) COMMENT '关联单据号',
    operator_id BIGINT COMMENT '操作人ID',
    operator_name VARCHAR(50) COMMENT '操作人姓名',
    occurrence_time DATETIME NOT NULL COMMENT '异动发生时间',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_movement_no (movement_no, deleted),
    INDEX idx_item (item_type, item_id),
    INDEX idx_batch_no (batch_no),
    INDEX idx_warehouse_id (warehouse_id),
    INDEX idx_biz_type (biz_type),
    INDEX idx_change_type (change_type),
    INDEX idx_occurrence_time (occurrence_time),
    INDEX idx_operator_id (operator_id),
    INDEX idx_related_bill (related_bill_type, related_bill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存异动流水表';

-- =====================================================
-- 初始化数据
-- =====================================================

-- 初始化用户账号 (密码: 123456)
INSERT INTO sys_user (username, password, real_name, phone, email, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统管理员', '13800138000', 'admin@example.com', 1),
('warehouse', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '仓库管理员', '13800138001', 'warehouse@example.com', 1),
('user', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '普通用户', '13800138002', 'user@example.com', 1);

-- 初始化角色
INSERT INTO sys_role (role_name, role_code, description, status, sort_order) VALUES
('管理员', 'ADMIN', '系统管理员，拥有所有权限', 1, 1),
('仓库管理员', 'WAREHOUSE', '仓库管理员，负责出入库管理', 1, 2),
('普通用户', 'USER', '普通用户，只能查看', 1, 3);

-- 分配用户角色
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),  -- admin -> 管理员
(2, 2),  -- warehouse -> 仓库管理员
(3, 3);  -- user -> 普通用户
