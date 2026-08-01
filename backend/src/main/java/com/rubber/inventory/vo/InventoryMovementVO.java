package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存异动VO
 */
@Data
public class InventoryMovementVO {

    private Long id;

    private String movementNo;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private String specification;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private String batchNo;

    private String bizType;

    private String changeType;

    private String direction;

    private BigDecimal quantity;

    private BigDecimal beforeQuantity;

    private BigDecimal afterQuantity;

    private BigDecimal unitPrice;

    private BigDecimal totalAmount;

    private String relatedBillType;

    private Long relatedBillId;

    private String relatedBillNo;

    private Long operatorId;

    private String operatorName;

    private LocalDateTime occurrenceTime;

    private String remark;
}
