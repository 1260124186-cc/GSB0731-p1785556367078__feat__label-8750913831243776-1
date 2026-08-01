package com.rubber.inventory.common;

import java.math.BigDecimal;

/**
 * 系统常量
 */
public final class Constants {

    private Constants() {
    }

    /** 系统默认密码 */
    public static final String DEFAULT_PASSWORD = "123456";

    /** 状态：正常 */
    public static final Integer STATUS_NORMAL = 1;

    /** 状态：禁用 */
    public static final Integer STATUS_DISABLED = 0;

    /** 物料类型：原料 */
    public static final String ITEM_TYPE_MATERIAL = "MATERIAL";

    /** 物料类型：产品 */
    public static final String ITEM_TYPE_PRODUCT = "PRODUCT";

    /** 预警类型：库存不足 */
    public static final String ALERT_TYPE_LOW_STOCK = "LOW_STOCK";

    /** 预警类型：库存超限 */
    public static final String ALERT_TYPE_OVER_STOCK = "OVER_STOCK";

    /** 预警类型：即将过期 */
    public static final String ALERT_TYPE_EXPIRING = "EXPIRING";

    /** 盘点状态：进行中 */
    public static final String CHECK_STATUS_IN_PROGRESS = "IN_PROGRESS";

    /** 盘点状态：已完成 */
    public static final String CHECK_STATUS_COMPLETED = "COMPLETED";

    /** 单位：公斤 */
    public static final String UNIT_KG = "公斤";

    /** 单位：吨 */
    public static final String UNIT_TON = "吨";

    /** 默认分页大小 */
    public static final int DEFAULT_PAGE_SIZE = 10;

    /** 最大分页大小 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 入库单号前缀 */
    public static final String ENTRY_NO_PREFIX = "RK";

    /** 出库单号前缀 */
    public static final String OUTBOUND_NO_PREFIX = "CK";

    /** 盘点单号前缀 */
    public static final String CHECK_NO_PREFIX = "PD";

    // ==================== 批次状态 ====================
    /** 批次状态：正常 */
    public static final String BATCH_STATUS_ACTIVE = "ACTIVE";
    /** 批次状态：冻结 */
    public static final String BATCH_STATUS_FROZEN = "FROZEN";
    /** 批次状态：耗尽 */
    public static final String BATCH_STATUS_EXHAUSTED = "EXHAUSTED";
    /** 批次状态：过期 */
    public static final String BATCH_STATUS_EXPIRED = "EXPIRED";

    // ==================== 批次来源类型 ====================
    /** 批次来源：原料入库 */
    public static final String BATCH_SOURCE_MATERIAL_ENTRY = "MATERIAL_ENTRY";
    /** 批次来源：产品入库 */
    public static final String BATCH_SOURCE_PRODUCT_INBOUND = "PRODUCT_INBOUND";
    /** 批次来源：库存调整 */
    public static final String BATCH_SOURCE_INVENTORY_ADJUST = "INVENTORY_ADJUST";
    /** 批次来源：盘点调整 */
    public static final String BATCH_SOURCE_INVENTORY_CHECK = "INVENTORY_CHECK";

    // ==================== 异动类型 ====================
    /** 异动类型：原料入库 */
    public static final String TXN_TYPE_MATERIAL_IN = "MATERIAL_IN";
    /** 异动类型：产品出库 */
    public static final String TXN_TYPE_PRODUCT_OUT = "PRODUCT_OUT";
    /** 异动类型：调整入库 */
    public static final String TXN_TYPE_ADJUST_IN = "INVENTORY_ADJUST_IN";
    /** 异动类型：调整出库 */
    public static final String TXN_TYPE_ADJUST_OUT = "INVENTORY_ADJUST_OUT";
    /** 异动类型：盘点调整 */
    public static final String TXN_TYPE_CHECK = "INVENTORY_CHECK";
    /** 异动类型：批次调拨 */
    public static final String TXN_TYPE_TRANSFER = "BATCH_TRANSFER";

    // ==================== 异动方向 ====================
    /** 异动方向：入库增加 */
    public static final String TXN_DIRECTION_IN = "IN";
    /** 异动方向：出库减少 */
    public static final String TXN_DIRECTION_OUT = "OUT";

    // ==================== 异常类型 ====================
    /** 异常类型：重复操作 */
    public static final String ABNORMAL_REPEAT = "REPEAT_OPERATION";
    /** 异常类型：大幅波动 */
    public static final String ABNORMAL_LARGE_FLUCTUATION = "LARGE_FLUCTUATION";
    /** 异常类型：负库存 */
    public static final String ABNORMAL_NEGATIVE_STOCK = "NEGATIVE_STOCK";
    /** 异常类型：非工作时间 */
    public static final String ABNORMAL_UNUSUAL_TIME = "UNUSUAL_TIME";

    // ==================== 预警级别 ====================
    /** 预警级别：低 */
    public static final String ALERT_LEVEL_LOW = "LOW";
    /** 预警级别：中 */
    public static final String ALERT_LEVEL_MEDIUM = "MEDIUM";
    /** 预警级别：高 */
    public static final String ALERT_LEVEL_HIGH = "HIGH";
    /** 预警级别：紧急 */
    public static final String ALERT_LEVEL_CRITICAL = "CRITICAL";

    // ==================== 预警来源 ====================
    /** 预警来源：定时检查 */
    public static final String ALERT_SOURCE_SCHEDULED = "SCHEDULED";
    /** 预警来源：实时触发 */
    public static final String ALERT_SOURCE_REALTIME = "REALTIME";
    /** 预警来源：手动创建 */
    public static final String ALERT_SOURCE_MANUAL = "MANUAL";

    // ==================== 预警处理状态 ====================
    /** 处理状态：待处理 */
    public static final String HANDLE_STATUS_PENDING = "PENDING";
    /** 处理状态：处理中 */
    public static final String HANDLE_STATUS_PROCESSING = "PROCESSING";
    /** 处理状态：已解决 */
    public static final String HANDLE_STATUS_RESOLVED = "RESOLVED";
    /** 处理状态：已忽略 */
    public static final String HANDLE_STATUS_IGNORED = "IGNORED";

    // ==================== 预警处理动作 ====================
    /** 处理动作：确认 */
    public static final String HANDLE_ACTION_CONFIRM = "CONFIRM";
    /** 处理动作：补货 */
    public static final String HANDLE_ACTION_SUPPLEMENT = "SUPPLEMENT";
    /** 处理动作：调拨 */
    public static final String HANDLE_ACTION_TRANSFER = "TRANSFER";
    /** 处理动作：报废 */
    public static final String HANDLE_ACTION_EXPIRE = "EXPIRE";
    /** 处理动作：忽略 */
    public static final String HANDLE_ACTION_IGNORE = "IGNORE";
    /** 处理动作：其他 */
    public static final String HANDLE_ACTION_OTHER = "OTHER";

    /** 大幅波动阈值（变动比例超过50%视为大幅波动） */
    public static final BigDecimal LARGE_FLUCTUATION_RATIO = new BigDecimal("0.5");
}
