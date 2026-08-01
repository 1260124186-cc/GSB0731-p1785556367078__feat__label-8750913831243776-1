package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 批次流水/库存异动记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_batch_transaction")
public class BatchTransaction extends BaseEntity {

    private Long batchId;

    private String batchNo;

    private String itemType;

    private Long itemId;

    private Long warehouseId;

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
}
