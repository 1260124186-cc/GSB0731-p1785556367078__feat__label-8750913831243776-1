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

    /** 是否存在未处理预警（按 物料+仓库+批次 判定） */
    private Boolean hasAlert;

    /** 是否存在异常异动（按 物料+仓库+批次 判定） */
    private Boolean hasAnomaly;
}
