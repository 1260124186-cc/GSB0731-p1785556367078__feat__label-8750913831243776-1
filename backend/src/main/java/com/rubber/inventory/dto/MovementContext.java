package com.rubber.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 库存异动上下文：在出入库/调整操作中携带来源单据信息，用于记录异动流水
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovementContext {

    /**
     * 异动类型：ENTRY/OUTBOUND/ADJUST/CHECK_DIFF
     */
    private String movementType;

    /**
     * 来源单据类型：ENTRY/OUTBOUND/ADJUST/CHECK
     */
    private String sourceType;

    /**
     * 来源单据ID
     */
    private Long sourceId;

    /**
     * 来源单据号
     */
    private String sourceNo;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 备注
     */
    private String remark;
}
