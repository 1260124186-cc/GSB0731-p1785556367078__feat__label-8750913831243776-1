package com.rubber.inventory.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 通用查询DTO
 */
@Data
public class QueryDTO {

    /**
     * 当前页码
     */
    private Integer current = 1;

    /**
     * 每页数量
     */
    private Integer size = 10;

    /**
     * 关键字（用于名称、编号等模糊搜索）
     */
    private String keyword;

    /**
     * 状态
     */
    private Integer status;

    /**
     * 品类ID
     */
    private Long categoryId;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 客户ID
     */
    private Long customerId;

    /**
     * 开始日期
     */
    private LocalDate startDate;

    /**
     * 结束日期
     */
    private LocalDate endDate;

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
     * 异动类型：IN-入库，OUT-出库，ADJUST-人工调整
     */
    private String changeType;

    /**
     * 异常类型：NORMAL-正常出入库，MANUAL_ADJUST-人工调整，ABNORMAL-异常波动，REPEAT-重复操作
     */
    private String anomalyType;

    /**
     * 库存来源：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，MANUAL_ADJUST-手动调整
     */
    private String bizType;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 规格（模糊匹配原料/产品规格）
     */
    private String spec;

    /**
     * 有效状态：NORMAL-有效，EXPIRING-临期，EXPIRED-已过期
     */
    private String validStatus;
}
