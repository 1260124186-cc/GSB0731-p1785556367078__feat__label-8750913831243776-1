package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 库存预警处理记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_alert_record")
public class InventoryAlertRecord extends BaseEntity {

    /**
     * 预警ID
     */
    private Long alertId;

    /**
     * 处理人ID
     */
    private Long handlerId;

    /**
     * 处理备注
     */
    private String handleRemark;

    /**
     * 处理时间
     */
    private LocalDateTime handleTime;
}
