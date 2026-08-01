package com.rubber.inventory.dto;

import lombok.Data;

/**
 * 预警处理DTO
 */
@Data
public class AlertHandleDTO {

    /**
     * 目标处理状态：PROCESSING-处理中，RESOLVED-已处理，IGNORED-已忽略，PENDING-重新打开
     */
    private String handleStatus;

    /**
     * 处理备注
     */
    private String handleRemark;
}
