package com.rubber.inventory.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 库存变动上下文（用于挂载异动流水与批次追踪信息）
 */
@Data
@Builder
public class StockChangeContext {

    /**
     * 业务类型：INBOUND/OUTBOUND/ADJUST/CHECK
     */
    private String bizType;

    /**
     * 关联单据类型
     */
    private String relatedBillType;

    /**
     * 关联单据ID
     */
    private Long relatedBillId;

    /**
     * 关联单据号
     */
    private String relatedBillNo;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 供应商ID（原料入库时记录批次来源）
     */
    private Long supplierId;

    /**
     * 备注
     */
    private String remark;

    public static StockChangeContext of(String bizType, String relatedBillType,
                                        Long relatedBillId, String relatedBillNo,
                                        Long operatorId, String remark) {
        return StockChangeContext.builder()
                .bizType(bizType)
                .relatedBillType(relatedBillType)
                .relatedBillId(relatedBillId)
                .relatedBillNo(relatedBillNo)
                .operatorId(operatorId)
                .remark(remark)
                .build();
    }

    public static StockChangeContext of(String bizType, String relatedBillType,
                                        Long relatedBillId, String relatedBillNo,
                                        Long operatorId, Long supplierId, String remark) {
        return StockChangeContext.builder()
                .bizType(bizType)
                .relatedBillType(relatedBillType)
                .relatedBillId(relatedBillId)
                .relatedBillNo(relatedBillNo)
                .operatorId(operatorId)
                .supplierId(supplierId)
                .remark(remark)
                .build();
    }
}
