package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存异动流水实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_movement")
public class InventoryMovement extends BaseEntity {

    /**
     * 异动单号
     */
    private String movementNo;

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
     * 异动类型：ENTRY-入库，OUTBOUND-出库，ADJUST-人工调整，CHECK_DIFF-盘点差异
     */
    private String movementType;

    /**
     * 异动方向：IN-增加，OUT-减少
     */
    private String direction;

    /**
     * 变化数量（绝对值）
     */
    private BigDecimal quantity;

    /**
     * 变化前数量
     */
    private BigDecimal beforeQuantity;

    /**
     * 变化后数量
     */
    private BigDecimal afterQuantity;

    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 来源单据类型：ENTRY-入库单，OUTBOUND-出库单，ADJUST-调整，CHECK-盘点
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
     * 异常标记：NORMAL-正常，ABNORMAL_FLUCTUATION-异常波动，DUPLICATE_OP-重复操作
     */
    private String anomalyType;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 异动时间
     */
    private LocalDateTime movementTime;

    /**
     * 备注
     */
    private String remark;
}
