package com.rubber.inventory.common;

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

    /** 预警类型：异常异动 */
    public static final String ALERT_TYPE_ABNORMAL_MOVEMENT = "ABNORMAL_MOVEMENT";

    /** 预警级别：提示 */
    public static final String ALERT_LEVEL_INFO = "INFO";

    /** 预警级别：警告 */
    public static final String ALERT_LEVEL_WARNING = "WARNING";

    /** 预警级别：严重 */
    public static final String ALERT_LEVEL_CRITICAL = "CRITICAL";

    /** 预警状态：待处理 */
    public static final String ALERT_STATUS_PENDING = "PENDING";

    /** 预警状态：处理中 */
    public static final String ALERT_STATUS_PROCESSING = "PROCESSING";

    /** 预警状态：已解决 */
    public static final String ALERT_STATUS_RESOLVED = "RESOLVED";

    /** 预警状态：已忽略 */
    public static final String ALERT_STATUS_IGNORED = "IGNORED";

    /** 预警来源：定时巡检 */
    public static final String ALERT_SOURCE_SCHEDULED = "SCHEDULED";

    /** 预警来源：手动触发 */
    public static final String ALERT_SOURCE_MANUAL = "MANUAL";

    /** 预警来源：库存变动触发 */
    public static final String ALERT_SOURCE_STOCK_CHANGE = "STOCK_CHANGE";

    /** 预警来源：阈值变更触发 */
    public static final String ALERT_SOURCE_THRESHOLD_CHANGE = "THRESHOLD_CHANGE";

    /** 批次状态：正常 */
    public static final String BATCH_STATUS_NORMAL = "NORMAL";

    /** 批次状态：已耗尽 */
    public static final String BATCH_STATUS_CONSUMED = "CONSUMED";

    /** 批次状态：已过期 */
    public static final String BATCH_STATUS_EXPIRED = "EXPIRED";

    /** 批次状态：冻结 */
    public static final String BATCH_STATUS_FROZEN = "FROZEN";

    /** 异动业务类型：入库 */
    public static final String MOVEMENT_BIZ_INBOUND = "INBOUND";

    /** 异动业务类型：出库 */
    public static final String MOVEMENT_BIZ_OUTBOUND = "OUTBOUND";

    /** 异动业务类型：库存调整 */
    public static final String MOVEMENT_BIZ_ADJUST = "ADJUST";

    /** 异动业务类型：盘点差异 */
    public static final String MOVEMENT_BIZ_CHECK = "CHECK";

    /** 异动性质：正常 */
    public static final String CHANGE_TYPE_NORMAL = "NORMAL";

    /** 异动性质：人工调整 */
    public static final String CHANGE_TYPE_MANUAL = "MANUAL";

    /** 异动性质：异常波动 */
    public static final String CHANGE_TYPE_ABNORMAL = "ABNORMAL";

    /** 异动性质：重复操作 */
    public static final String CHANGE_TYPE_DUPLICATE = "DUPLICATE";

    /** 异动方向：入库增加 */
    public static final String DIRECTION_IN = "IN";

    /** 异动方向：出库减少 */
    public static final String DIRECTION_OUT = "OUT";

    /** 异动单号前缀 */
    public static final String MOVEMENT_NO_PREFIX = "YD";

    /** 批次单号前缀（批次追踪流水，非批次号本身） */
    public static final String BATCH_TRACE_NO_PREFIX = "PC";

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
}
