package com.rubber.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 预警处理DTO
 */
@Data
public class AlertHandleDTO {

    /**
     * 处理状态：RESOLVED-已解决，IGNORED-已忽略，PROCESSING-处理中
     */
    @NotBlank(message = "处理状态不能为空")
    private String status;

    /**
     * 处理备注
     */
    private String handleRemark;
}
