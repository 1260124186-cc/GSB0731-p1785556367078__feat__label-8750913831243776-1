package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存异动流水VO
 */
@Data
public class InventoryMovementVO {

    private Long id;

    private String movementNo;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private String batchNo;

    private String movementType;

    private String direction;

    private BigDecimal quantity;

    private String unit;

    private BigDecimal beforeQuantity;

    private BigDecimal afterQuantity;

    private BigDecimal unitPrice;

    private String sourceType;

    private Long sourceId;

    private String sourceNo;

    private String anomalyType;

    private Long operatorId;

    private String operatorName;

    private LocalDateTime movementTime;

    private String remark;
}
