package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 批次追踪链路VO
 */
@Data
public class BatchTraceVO {

    /**
     * 批次基本信息
     */
    private BatchVO batch;

    /**
     * 入库记录（原料批次对应原料入库单，产品批次对应产品入库/调整记录）
     */
    private List<InventoryMovementVO> inboundRecords;

    /**
     * 出库记录
     */
    private List<InventoryMovementVO> outboundRecords;

    /**
     * 调整/盘点记录
     */
    private List<InventoryMovementVO> adjustRecords;

    /**
     * 完整异动时间线（按时间正序）
     */
    private List<InventoryMovementVO> timeline;

    /**
     * 相关预警
     */
    private List<AlertVO> alerts;

    /**
     * 当前库存分布（按仓库/库位）
     */
    private List<InventoryVO> inventoryDistribution;

    /**
     * 累计入库
     */
    private BigDecimal totalIn;

    /**
     * 累计出库
     */
    private BigDecimal totalOut;

    /**
     * 当前结存
     */
    private BigDecimal currentBalance;
}
