package com.rubber.inventory.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 库存扣减明细（FIFO拆批结果）
 */
@Data
public class StockDeductionDetail {

    private Long inventoryId;

    private String batchNo;

    private String storageLocation;

    private BigDecimal beforeQuantity;

    private BigDecimal deductedQuantity;

    private BigDecimal afterQuantity;

    private BigDecimal avgCost;

    public StockDeductionDetail() {}

    public StockDeductionDetail(Long inventoryId, String batchNo, String storageLocation,
                                 BigDecimal beforeQuantity, BigDecimal deductedQuantity,
                                 BigDecimal afterQuantity, BigDecimal avgCost) {
        this.inventoryId = inventoryId;
        this.batchNo = batchNo;
        this.storageLocation = storageLocation;
        this.beforeQuantity = beforeQuantity;
        this.deductedQuantity = deductedQuantity;
        this.afterQuantity = afterQuantity;
        this.avgCost = avgCost;
    }
}
