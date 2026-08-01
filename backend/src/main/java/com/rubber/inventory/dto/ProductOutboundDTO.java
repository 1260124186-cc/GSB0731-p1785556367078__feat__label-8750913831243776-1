package com.rubber.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 产品出库DTO
 */
@Data
public class ProductOutboundDTO {

    private Long id;

    @NotNull(message = "产品ID不能为空")
    private Long productId;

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

    @NotNull(message = "客户ID不能为空")
    private Long customerId;

    private String destination;

    @NotNull(message = "仓库ID不能为空")
    private Long warehouseId;

    private String storageLocation;

    @NotNull(message = "出库日期不能为空")
    private LocalDate outboundDate;

    private String transportMethod;

    private String transporter;

    private String trackingNo;

    private String remark;
}
