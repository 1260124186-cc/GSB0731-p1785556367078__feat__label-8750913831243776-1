package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存预警实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_alert")
public class InventoryAlert extends BaseEntity {

    private Long inventoryId;

    private String itemType;

    private Long itemId;

    private Long warehouseId;

    private String batchNo;

    private String alertType;

    private String alertLevel;

    private BigDecimal thresholdValue;

    private BigDecimal currentValue;

    private String triggerCondition;

    private String alertMessage;

    private String alertSource;

    private Integer isHandled;

    private String handleStatus;

    private LocalDateTime alertTime;

    private Long handlerId;

    private LocalDateTime handleTime;

    private String handleRemark;
}
