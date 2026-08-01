package com.rubber.inventory.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AlertHandleDTO {

    private String handleStatus;

    private String handleAction;

    private String handleRemark;

    private BigDecimal beforeQuantity;

    private BigDecimal afterQuantity;
}
