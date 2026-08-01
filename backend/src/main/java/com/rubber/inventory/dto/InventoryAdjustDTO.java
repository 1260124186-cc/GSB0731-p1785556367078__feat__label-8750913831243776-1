package com.rubber.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 库存调整DTO（支持增减与调整原因）
 */
@Data
public class InventoryAdjustDTO {

    @NotBlank(message = "物料类型不能为空")
    private String itemType;

    @NotNull(message = "物料ID不能为空")
    private Long itemId;

    @NotNull(message = "仓库ID不能为空")
    private Long warehouseId;

    private String storageLocation;

    @NotBlank(message = "批次号不能为空")
    private String batchNo;

    /**
     * 调整数量：正数为增加，负数为减少
     */
    @NotNull(message = "调整数量不能为空")
    private BigDecimal quantity;

    private BigDecimal unitPrice;

    /**
     * 调整原因
     */
    private String adjustReason;

    private String remark;
}
