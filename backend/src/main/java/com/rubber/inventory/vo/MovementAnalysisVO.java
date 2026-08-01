package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 库存异动分析VO
 */
@Data
public class MovementAnalysisVO {

    /**
     * 异动总笔数
     */
    private Long totalMovements;

    /**
     * 入库总量
     */
    private BigDecimal totalInQuantity;

    /**
     * 出库总量
     */
    private BigDecimal totalOutQuantity;

    /**
     * 净变动量
     */
    private BigDecimal netChange;

    /**
     * 异常波动笔数
     */
    private Long abnormalCount;

    /**
     * 重复操作笔数
     */
    private Long duplicateCount;

    /**
     * 人工调整笔数
     */
    private Long manualCount;

    /**
     * 按业务类型统计
     */
    private List<Map<String, Object>> byBizType;

    /**
     * 按异动性质统计
     */
    private List<Map<String, Object>> byChangeType;

    /**
     * 按物料统计
     */
    private List<Map<String, Object>> byItem;

    /**
     * 按仓库统计
     */
    private List<Map<String, Object>> byWarehouse;

    /**
     * 按操作人统计
     */
    private List<Map<String, Object>> byOperator;

    /**
     * 按日趋势
     */
    private List<Map<String, Object>> trend;
}
