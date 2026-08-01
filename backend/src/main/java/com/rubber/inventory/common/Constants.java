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

    /** 预警类型：接近阈值 */
    public static final String ALERT_TYPE_NEAR_THRESHOLD = "NEAR_THRESHOLD";

    /** 接近阈值系数（原料）：库存 <= 最低警戒线 * 1.2 视为接近下限 */
    public static final BigDecimal NEAR_THRESHOLD_RATIO = new BigDecimal("1.2");

    /** 接近阈值系数（产品）：库存 >= 最高限额 * 0.8 视为接近上限 */
    public static final BigDecimal NEAR_THRESHOLD_UPPER_RATIO = new BigDecimal("0.8");

    /** 预警来源：定时扫描 */
    public static final String ALERT_SOURCE_SCHEDULED = "SCHEDULED";

    /** 预警来源：实时触发 */
    public static final String ALERT_SOURCE_REALTIME = "REALTIME";

    /** 预警来源：手工 */
    public static final String ALERT_SOURCE_MANUAL = "MANUAL";

    /** 预警级别：提示 */
    public static final String ALERT_LEVEL_INFO = "INFO";

    /** 预警级别：警告 */
    public static final String ALERT_LEVEL_WARNING = "WARNING";

    /** 预警级别：严重 */
    public static final String ALERT_LEVEL_CRITICAL = "CRITICAL";

    /** 预警处理状态：待处理 */
    public static final String HANDLE_STATUS_PENDING = "PENDING";

    /** 预警处理状态：处理中 */
    public static final String HANDLE_STATUS_PROCESSING = "PROCESSING";

    /** 预警处理状态：已处理 */
    public static final String HANDLE_STATUS_RESOLVED = "RESOLVED";

    /** 预警处理状态：已忽略 */
    public static final String HANDLE_STATUS_IGNORED = "IGNORED";

    /** 异动类型：入库 */
    public static final String MOVEMENT_TYPE_ENTRY = "ENTRY";

    /** 异动类型：出库 */
    public static final String MOVEMENT_TYPE_OUTBOUND = "OUTBOUND";

    /** 异动类型：人工调整 */
    public static final String MOVEMENT_TYPE_ADJUST = "ADJUST";

    /** 异动类型：盘点差异 */
    public static final String MOVEMENT_TYPE_CHECK_DIFF = "CHECK_DIFF";

    /** 异动方向：增加 */
    public static final String MOVEMENT_DIRECTION_IN = "IN";

    /** 异动方向：减少 */
    public static final String MOVEMENT_DIRECTION_OUT = "OUT";

    /** 异常标记：正常 */
    public static final String ANOMALY_TYPE_NORMAL = "NORMAL";

    /** 异常标记：异常波动 */
    public static final String ANOMALY_TYPE_ABNORMAL_FLUCTUATION = "ABNORMAL_FLUCTUATION";

    /** 异常标记：重复操作 */
    public static final String ANOMALY_TYPE_DUPLICATE_OP = "DUPLICATE_OP";

    /** 异动单号前缀 */
    public static final String MOVEMENT_NO_PREFIX = "MV";

    /** 批次状态：正常 */
    public static final String BATCH_STATUS_NORMAL = "NORMAL";

    /** 批次状态：临期 */
    public static final String BATCH_STATUS_NEAR_EXPIRY = "NEAR_EXPIRY";

    /** 批次状态：已过期 */
    public static final String BATCH_STATUS_EXPIRED = "EXPIRED";

    /** 批次状态：已耗尽 */
    public static final String BATCH_STATUS_DEPLETED = "DEPLETED";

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
