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
