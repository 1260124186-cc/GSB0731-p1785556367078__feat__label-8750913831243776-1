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

    /** 预警级别：高 */
    public static final String ALERT_LEVEL_HIGH = "HIGH";

    /** 预警级别：中 */
    public static final String ALERT_LEVEL_MEDIUM = "MEDIUM";

    /** 预警级别：低 */
    public static final String ALERT_LEVEL_LOW = "LOW";

    /** 预警来源：定时检测 */
    public static final String ALERT_SOURCE_SCHEDULED = "SCHEDULED";

    /** 预警来源：实时触发 */
    public static final String ALERT_SOURCE_REALTIME = "REALTIME";

    /** 预警来源：手动检测 */
    public static final String ALERT_SOURCE_MANUAL = "MANUAL";

    /** 异动类型：入库 */
    public static final String CHANGE_TYPE_IN = "IN";

    /** 异动类型：出库 */
    public static final String CHANGE_TYPE_OUT = "OUT";

    /** 异动类型：人工调整 */
    public static final String CHANGE_TYPE_ADJUST = "ADJUST";

    /** 库存来源：原料入库 */
    public static final String BIZ_TYPE_MATERIAL_ENTRY = "MATERIAL_ENTRY";

    /** 库存来源：产品出库 */
    public static final String BIZ_TYPE_PRODUCT_OUTBOUND = "PRODUCT_OUTBOUND";

    /** 库存来源：手动调整 */
    public static final String BIZ_TYPE_MANUAL_ADJUST = "MANUAL_ADJUST";

    /** 异常类型：正常出入库 */
    public static final String ANOMALY_TYPE_NORMAL = "NORMAL";

    /** 异常类型：人工调整 */
    public static final String ANOMALY_TYPE_MANUAL_ADJUST = "MANUAL_ADJUST";

    /** 异常类型：异常波动 */
    public static final String ANOMALY_TYPE_ABNORMAL = "ABNORMAL";

    /** 异常类型：重复操作 */
    public static final String ANOMALY_TYPE_REPEAT = "REPEAT";

    /** 批次状态：正常 */
    public static final String BATCH_STATUS_NORMAL = "NORMAL";

    /** 批次状态：冻结 */
    public static final String BATCH_STATUS_FROZEN = "FROZEN";

    /** 有效状态：有效（无过期日期或距过期超过30天） */
    public static final String VALID_STATUS_NORMAL = "NORMAL";

    /** 有效状态：临期（30天内过期） */
    public static final String VALID_STATUS_EXPIRING = "EXPIRING";

    /** 有效状态：已过期 */
    public static final String VALID_STATUS_EXPIRED = "EXPIRED";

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
