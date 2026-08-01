package com.rubber.inventory.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库存异动查询DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MovementQueryDTO extends QueryDTO {

    /**
     * 物料ID
     */
    private Long itemId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 异动类型：ENTRY/OUTBOUND/ADJUST/CHECK_DIFF
     */
    private String movementType;

    /**
     * 异常标记：NORMAL/ABNORMAL_FLUCTUATION/DUPLICATE_OP
     */
    private String anomalyType;

    /**
     * 操作人ID
     */
    private Long operatorId;
}
