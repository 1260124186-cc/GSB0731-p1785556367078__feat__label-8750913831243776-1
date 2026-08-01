package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 库存盘点实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_check")
public class InventoryCheck extends BaseEntity {

    /**
     * 盘点单号
     */
    private String checkNo;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 盘点日期
     */
    private LocalDate checkDate;

    /**
     * 盘点状态：IN_PROGRESS-进行中，COMPLETED-已完成
     */
    private String checkStatus;

    /**
     * 盘点人
     */
    private String checker;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 备注
     */
    private String remark;
}
