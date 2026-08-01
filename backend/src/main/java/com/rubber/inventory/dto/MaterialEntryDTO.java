package com.rubber.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 原料入库DTO
 */
@Data
public class MaterialEntryDTO {

    private Long id;

    @NotNull(message = "原料ID不能为空")
    private Long materialId;

    @NotBlank(message = "批次号不能为空")
    private String batchNo;

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0.01", message = "数量必须大于0")
    private BigDecimal quantity;

    @NotBlank(message = "单位不能为空")
    private String unit;

    @NotNull(message = "单价不能为空")
    @DecimalMin(value = "0", message = "单价不能为负数")
    private BigDecimal unitPrice;

    @NotNull(message = "供应商ID不能为空")
    private Long supplierId;

    private String originLocation;

    @NotNull(message = "仓库ID不能为空")
    private Long warehouseId;

    private String storageLocation;

    @NotNull(message = "入库日期不能为空")
    private LocalDate entryDate;

    private String inspectionNo;

    private String inspectionResult;

    private String inspector;

    private String remark;
}
