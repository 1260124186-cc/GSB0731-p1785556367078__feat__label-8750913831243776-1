package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 库存VO
 */
@Data
public class InventoryVO {

    private Long id;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private String spec;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private String batchNo;

    /**
     * 批次状态：NORMAL-正常，FROZEN-冻结
     */
    private String batchStatus;

    private BigDecimal quantity;

    private String unit;

    private BigDecimal avgCost;

    private BigDecimal totalValue;

    private LocalDate productionDate;

    private LocalDate expiryDate;

    private Integer daysToExpiry;
}
