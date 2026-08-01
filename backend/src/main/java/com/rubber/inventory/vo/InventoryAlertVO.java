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

    private String alertType;

    private String alertSource;

    private String alertLevel;

    private String alertMessage;

    private String triggerCondition;

    private BigDecimal currentStock;

    private BigDecimal threshold;

    private Integer isHandled;

    private String handleStatus;

    private LocalDateTime alertTime;

    private Long handlerId;

    private String handlerName;

    private LocalDateTime handleTime;

    private String handleRemark;
}
