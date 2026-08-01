package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存异动实体（库存变化流水）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_transaction")
public class InventoryTransaction extends BaseEntity {

    /**
     * 物料类型：MATERIAL-原料，PRODUCT-产品
     */
    private String itemType;

    /**
     * 物料ID
     */
    private Long itemId;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 库位编号
     */
    private String storageLocation;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 异动类型：IN-入库，OUT-出库，ADJUST-人工调整
     */
    private String changeType;

    /**
     * 库存来源：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，MANUAL_ADJUST-手动调整
     */
    private String bizType;

    /**
     * 来源单据ID
     */
    private Long bizId;

    /**
     * 来源单据号
     */
    private String bizNo;

    /**
     * 变动数量（IN/OUT为正数；ADJUST带符号：正-增，负-减）
     */
    private BigDecimal changeQuantity;

    /**
     * 变动前数量（同批次）
     */
    private BigDecimal beforeQuantity;

    /**
     * 变动后数量（同批次）
     */
    private BigDecimal afterQuantity;

    /**
     * 异常类型：NORMAL-正常出入库，MANUAL_ADJUST-人工调整，ABNORMAL-异常波动，REPEAT-重复操作
     */
    private String anomalyType;

    /**
     * 单位
     */
    private String unit;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 备注
     */
    private String remark;

    /**
     * 异动时间
     */
    private LocalDateTime transTime;
}
