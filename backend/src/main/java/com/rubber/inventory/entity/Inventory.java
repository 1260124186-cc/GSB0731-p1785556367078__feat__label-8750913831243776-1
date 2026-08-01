package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 库存实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory")
public class Inventory extends BaseEntity {

    /**
     * 物料类型：MATERIAL-原料，PRODUCT-产品
     */
    private String itemType;

    /**
     * 物料ID（原料ID或产品ID）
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
     * 批次状态：NORMAL-正常，FROZEN-冻结
     */
    private String batchStatus;

    /**
     * 库存数量
     */
    private BigDecimal quantity;

    /**
     * 平均成本
     */
    private BigDecimal avgCost;

    /**
     * 生产日期
     */
    private LocalDate productionDate;

    /**
     * 过期日期
     */
    private LocalDate expiryDate;
}
