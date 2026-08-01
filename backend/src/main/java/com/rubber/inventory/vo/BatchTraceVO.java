package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 批次追踪VO：聚合某物料某批次的库存分布、出入库单据、异动流水与关联预警
 */
@Data
public class BatchTraceVO {

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private String unit;

    private String batchNo;

    /**
     * 当前批次总库存
     */
    private BigDecimal totalQuantity;

    /**
     * 当前批次库存总价值
     */
    private BigDecimal totalValue;

    /**
     * 是否存在未处理预警
     */
    private Boolean hasUnhandledAlert;

    /**
     * 批次库存分布（按仓库/库位）
     */
    private List<InventoryVO> inventories;

    /**
     * 关联入库记录
     */
    private List<MaterialEntryVO> entries;

    /**
     * 关联出库记录
     */
    private List<ProductOutboundVO> outbounds;

    /**
     * 批次异动流水
     */
    private List<InventoryTransactionVO> transactions;

    /**
     * 关联预警
     */
    private List<InventoryAlertVO> alerts;
}
