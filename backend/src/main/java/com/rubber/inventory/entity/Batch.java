package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 批次主表实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_batch")
public class Batch extends BaseEntity {

    private String batchNo;

    private String itemType;

    private Long itemId;

    private Long warehouseId;

    private String storageLocation;

    private Long supplierId;

    private Long customerId;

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
}
