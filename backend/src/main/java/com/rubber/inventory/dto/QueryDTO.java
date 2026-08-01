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
     * 异动业务类型
     */
    private String bizType;

    /**
     * 异动性质
     */
    private String changeType;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 预警级别
     */
    private String alertLevel;

    /**
     * 处理状态（预警）
     */
    private String alertStatus;

    /**
     * 预警来源
     */
    private String source;

    /**
     * 批次状态
     */
    private String batchStatus;
}
