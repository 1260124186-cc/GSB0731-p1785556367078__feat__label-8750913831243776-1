package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 批次档案实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_batch")
public class Batch extends BaseEntity {

    /**
     * 批次号
     */
    private String batchNo;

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
     * 供应商ID（原料批次）
     */
    private Long supplierId;

    /**
     * 供应商名称（冗余）
     */
    private String supplierName;

    /**
     * 入库仓库ID
     */
    private Long warehouseId;

    /**
     * 库位编号
     */
    private String storageLocation;

    /**
     * 生产日期
     */
    private LocalDate productionDate;

    /**
     * 过期日期
     */
    private LocalDate expiryDate;

    /**
     * 保质期天数
     */
    private Integer shelfLifeDays;

    /**
     * 批次状态：NORMAL-正常，CONSUMED-已耗尽，EXPIRED-已过期，FROZEN-冻结
     */
    private String batchStatus;

    /**
     * 累计入库数量
     */
    private BigDecimal totalInQuantity;

    /**
     * 累计出库数量
     */
    private BigDecimal totalOutQuantity;

    /**
     * 当前结存数量
     */
    private BigDecimal currentQuantity;

    /**
     * 平均成本
     */
    private BigDecimal avgCost;

    /**
     * 来源入库单ID
     */
    private Long sourceEntryId;

    /**
     * 来源入库单号
     */
    private String sourceEntryNo;

    /**
     * 首次入库时间
     */
    private LocalDateTime firstInTime;

    /**
     * 最后异动时间
     */
    private LocalDateTime lastMovementTime;

    /**
     * 备注
     */
    private String remark;
}
