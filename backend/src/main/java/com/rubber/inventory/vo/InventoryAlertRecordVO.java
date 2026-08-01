package com.rubber.inventory.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存预警处理记录VO
 */
@Data
public class InventoryAlertRecordVO {

    private Long id;

    private Long alertId;

    private String action;

    private String fromStatus;

    private String toStatus;

    private Long handlerId;

    private String handlerName;

    private String handleRemark;

    private LocalDateTime handleTime;
}
