package com.rubber.inventory.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BatchTransactionQueryDTO extends QueryDTO {

    private Long itemId;

    private String transactionType;

    private String direction;

    private Long operatorId;

    private String batchNo;

    private Integer isAbnormal;
}
