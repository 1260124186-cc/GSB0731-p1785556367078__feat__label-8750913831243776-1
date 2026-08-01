package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存预警VO
 */
@Data
public class AlertVO {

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

    private String alertLevel;

    private String alertMessage;

    private BigDecimal thresholdValue;

    private BigDecimal currentQuantity;

    private String source;

    private String status;

    private Integer isHandled;

    private LocalDateTime alertTime;

    private Long handlerId;

    private String handlerName;

    private LocalDateTime handleTime;

    private String handleRemark;
}
