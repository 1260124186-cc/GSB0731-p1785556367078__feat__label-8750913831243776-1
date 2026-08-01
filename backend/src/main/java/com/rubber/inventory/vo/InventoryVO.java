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

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private String batchNo;

    private BigDecimal quantity;

    private String unit;

    private BigDecimal avgCost;

    private BigDecimal totalValue;

    private LocalDate productionDate;

    private LocalDate expiryDate;

    private Integer daysToExpiry;

    /**
     * 批次状态：NORMAL/CONSUMED/EXPIRED/FROZEN
     */
    private String batchStatus;

    /**
     * 是否存在未处理预警
     */
    private Boolean hasAlert;

    /**
     * 规格
     */
    private String specification;
}
