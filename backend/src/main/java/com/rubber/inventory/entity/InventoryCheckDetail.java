package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 库存盘点明细实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_check_detail")
public class InventoryCheckDetail extends BaseEntity {

    /**
     * 盘点ID
     */
    private Long checkId;

    /**
     * 库存ID
     */
    private Long inventoryId;

    /**
     * 物料类型
     */
    private String itemType;

    /**
     * 物料ID
     */
    private Long itemId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 库位
     */
    private String storageLocation;

    /**
     * 账面数量
     */
    private BigDecimal bookQuantity;

    /**
     * 实盘数量
     */
    private BigDecimal actualQuantity;

    /**
     * 差异数量
     */
    private BigDecimal differenceQuantity;

    /**
     * 差异原因
     */
    private String differenceReason;

    /**
     * 备注
     */
    private String remark;
}
