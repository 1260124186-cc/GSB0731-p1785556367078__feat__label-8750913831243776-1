package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class BatchTransactionVO {

    private Long id;

    private Long batchId;

    private String batchNo;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private String transactionType;

    private String direction;

    private BigDecimal quantity;

    private BigDecimal beforeQuantity;

    private BigDecimal afterQuantity;

    private BigDecimal unitPrice;

    private String sourceType;

    private Long sourceId;

    private String sourceNo;

    private String relatedBatchNo;

    private Long operatorId;

    private String operatorName;

    private LocalDateTime transactionTime;

    private String remark;

    private Integer isAbnormal;

    private String abnormalType;

    private LocalDateTime createTime;
}
