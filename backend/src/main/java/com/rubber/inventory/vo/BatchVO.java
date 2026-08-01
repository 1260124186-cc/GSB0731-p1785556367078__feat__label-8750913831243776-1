package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 批次档案VO
 */
@Data
public class BatchVO {

    private Long id;

    private String batchNo;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private String specification;

    private Long supplierId;

    private String supplierName;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private LocalDate productionDate;

    private LocalDate expiryDate;

    private Integer shelfLifeDays;

    private String batchStatus;

    private BigDecimal totalInQuantity;

    private BigDecimal totalOutQuantity;

    private BigDecimal currentQuantity;

    private BigDecimal avgCost;

    private Long sourceEntryId;

    private String sourceEntryNo;

    private LocalDateTime firstInTime;

    private LocalDateTime lastMovementTime;

    private Integer daysToExpiry;

    private String remark;
}
