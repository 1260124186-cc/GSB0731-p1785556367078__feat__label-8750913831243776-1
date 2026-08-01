package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 原料入库VO
 */
@Data
public class MaterialEntryVO {

    private Long id;

    private String entryNo;

    private Long materialId;

    private String materialCode;

    private String materialName;

    private String batchNo;

    private BigDecimal quantity;

    private String unit;

    private BigDecimal unitPrice;

    private BigDecimal totalAmount;

    private Long supplierId;

    private String supplierName;

    private String originLocation;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private LocalDate entryDate;

    private String inspectionNo;

    private String inspectionResult;

    private String inspector;

    private String remark;

    private LocalDateTime createTime;
}
