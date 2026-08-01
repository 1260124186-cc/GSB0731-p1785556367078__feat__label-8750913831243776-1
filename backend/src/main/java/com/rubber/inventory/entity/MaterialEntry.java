package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 原料入库实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_material_entry")
public class MaterialEntry extends BaseEntity {

    /**
     * 入库单号
     */
    private String entryNo;

    /**
     * 原料ID
     */
    private Long materialId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 数量
     */
    private BigDecimal quantity;

    /**
     * 单位
     */
    private String unit;

    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 总金额
     */
    private BigDecimal totalAmount;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 来源地
     */
    private String originLocation;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 库位编号
     */
    private String storageLocation;

    /**
     * 入库日期
     */
    private LocalDate entryDate;

    /**
     * 检验报告编号
     */
    private String inspectionNo;

    /**
     * 检验结果
     */
    private String inspectionResult;

    /**
     * 检验员
     */
    private String inspector;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 备注
     */
    private String remark;
}
