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
     * 物料编号（冗余）
     */
    private String itemCode;

    /**
     * 物料名称（冗余）
     */
    private String itemName;

    /**
     * 规格
     */
    private String specification;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 仓库名称（冗余）
     */
    private String warehouseName;

    /**
     * 库位编号
     */
    private String storageLocation;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 业务类型：INBOUND-入库，OUTBOUND-出库，ADJUST-库存调整，CHECK-盘点差异
     */
    private String bizType;

    /**
     * 异动性质：NORMAL-正常，MANUAL-人工调整，ABNORMAL-异常波动，DUPLICATE-重复操作
     */
    private String changeType;

    /**
     * 方向：IN-入库增加，OUT-出库减少
     */
    private String direction;

    /**
     * 变动数量（正数）
     */
    private BigDecimal quantity;

    /**
     * 变动前库存
     */
    private BigDecimal beforeQuantity;

    /**
     * 变动后库存
     */
    private BigDecimal afterQuantity;

    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 金额
     */
    private BigDecimal totalAmount;

    /**
     * 关联单据类型：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，INVENTORY_CHECK-盘点单，INVENTORY_ADJUST-手动调整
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
     * 操作人姓名
     */
    private String operatorName;

    /**
     * 异动发生时间
     */
    private LocalDateTime occurrenceTime;

    /**
     * 备注
     */
    private String remark;
}
