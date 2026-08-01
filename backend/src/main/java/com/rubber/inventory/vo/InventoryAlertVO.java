package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存预警VO
 */
@Data
public class InventoryAlertVO {

    private Long id;

    private Long inventoryId;

    private String itemType;

    private Long itemId;

    private String itemCode;

    private String itemName;

    private Long warehouseId;

    private String warehouseName;

    private String batchNo;

    /**
     * 预警类型：LOW_STOCK-库存不足，OVER_STOCK-库存超限，EXPIRING-即将过期
     */
    private String alertType;

    /**
     * 预警级别：HIGH-高，MEDIUM-中，LOW-低
     */
    private String alertLevel;

    /**
     * 预警来源：SCHEDULED-定时检测，REALTIME-实时触发，MANUAL-手动检测
     */
    private String alertSource;

    private String triggerCondition;

    private BigDecimal currentQuantity;

    private BigDecimal thresholdValue;

    private String alertMessage;

    /**
     * 处理状态：0-未处理，1-已处理
     */
    private Integer isHandled;

    private LocalDateTime alertTime;

    private Long handlerId;

    private String handlerName;

    private LocalDateTime handleTime;

    private String handleRemark;
}
