package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class BatchVO {

    private Long id;

    private String batchNo;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private Long supplierId;

    private String supplierName;

    private Long customerId;

    private String customerName;

    private String sourceType;

    private Long sourceId;

    private String sourceNo;

    private LocalDate productionDate;

    private LocalDate expiryDate;

    private BigDecimal initialQuantity;

    private BigDecimal currentQuantity;

    private String unit;

    private BigDecimal unitPrice;

    private String batchStatus;

    private Long operatorId;

    private String remark;

    private LocalDateTime createTime;

    private Integer daysToExpiry;

    private Boolean hasAlert;
}
