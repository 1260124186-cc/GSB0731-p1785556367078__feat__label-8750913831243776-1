package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存预警处理记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_alert_handle")
public class InventoryAlertHandle extends BaseEntity {

    private Long alertId;

    private String handleStatus;

    private String handleAction;

    private Long handlerId;

    private String handlerName;

    private LocalDateTime handleTime;

    private String handleRemark;

    private BigDecimal beforeQuantity;

    private BigDecimal afterQuantity;
}
