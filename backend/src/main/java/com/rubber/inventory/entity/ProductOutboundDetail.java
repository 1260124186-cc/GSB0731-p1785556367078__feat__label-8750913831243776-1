package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 产品出库拆批明细实体
 * 记录每笔出库单FIFO扣减涉及的每个批次及数量
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_product_outbound_detail")
public class ProductOutboundDetail extends BaseEntity {

    /**
     * 出库单ID
     */
    private Long outboundId;

    /**
     * 出库单号
     */
    private String outboundNo;

    /**
     * 库存记录ID
     */
    private Long inventoryId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 库位
     */
    private String storageLocation;

    /**
     * 扣减前库存数量
     */
    private BigDecimal beforeQuantity;

    /**
     * 本次扣减数量
     */
    private BigDecimal deductedQuantity;

    /**
     * 扣减后库存数量
     */
    private BigDecimal afterQuantity;

    /**
     * 库存成本单价
     */
    private BigDecimal avgCost;
}
