package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存异动VO
 */
@Data
public class InventoryTransactionVO {

    private Long id;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private String batchNo;

    /**
     * 异动类型：IN-入库，OUT-出库，ADJUST-人工调整
     */
    private String changeType;

    /**
     * 库存来源：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，MANUAL_ADJUST-手动调整
     */
    private String bizType;

    private Long bizId;

    private String bizNo;

    private BigDecimal changeQuantity;

    private BigDecimal beforeQuantity;

    private BigDecimal afterQuantity;

    /**
     * 异常类型：NORMAL-正常出入库，MANUAL_ADJUST-人工调整，ABNORMAL-异常波动，REPEAT-重复操作
     */
    private String anomalyType;

    private String unit;

    private Long operatorId;

    private String operatorName;

    private String remark;

    private LocalDateTime transTime;
}
