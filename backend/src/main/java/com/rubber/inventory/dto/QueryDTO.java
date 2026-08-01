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
     * 仅看存在未处理预警的库存（库存列表筛选）
     */
    private Boolean hasAlert;

    /**
     * 仅看存在异常异动的库存（库存列表筛选）
     */
    private Boolean hasAnomaly;

    /**
     * 规格（原料/产品规格模糊匹配）
     */
    private String spec;

    /**
     * 有效状态（批次状态）：NORMAL/NEAR_EXPIRY/EXPIRED/DEPLETED
     */
    private String batchStatus;
}
