package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 仪表盘数据VO
 */
@Data
public class DashboardVO {

    /**
     * 原料库存总量
     */
    private BigDecimal materialTotalQuantity;

    /**
     * 原料库存总值
     */
    private BigDecimal materialTotalValue;

    /**
     * 产品库存总量
     */
    private BigDecimal productTotalQuantity;

    /**
     * 产品库存总值
     */
    private BigDecimal productTotalValue;

    /**
     * 今日入库数量
     */
    private Integer todayEntryCount;

    /**
     * 今日出库数量
     */
    private Integer todayOutboundCount;

    /**
     * 待处理预警数量
     */
    private Integer alertCount;

    /**
     * 供应商数量
     */
    private Integer supplierCount;

    /**
     * 客户数量
     */
    private Integer customerCount;

    /**
     * 近7天入库趋势
     */
    private List<Map<String, Object>> entryTrend;

    /**
     * 近7天出库趋势
     */
    private List<Map<String, Object>> outboundTrend;

    /**
     * 库存分布（按仓库）
     */
    private List<Map<String, Object>> inventoryDistribution;
}
