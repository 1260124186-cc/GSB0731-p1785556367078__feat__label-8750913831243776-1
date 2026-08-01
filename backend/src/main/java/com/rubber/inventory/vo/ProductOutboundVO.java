package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 产品出库VO
 */
@Data
public class ProductOutboundVO {

    private Long id;

    private String outboundNo;

    private Long productId;

    private String productCode;

    private String productName;

    private String batchNo;

    private BigDecimal quantity;

    private String unit;

    private BigDecimal unitPrice;

    private BigDecimal totalAmount;

    private Long customerId;

    private String customerName;

    private String destination;

    private Long warehouseId;

    private String warehouseName;

    private String storageLocation;

    private LocalDate outboundDate;

    private String transportMethod;

    private String transporter;

    private String trackingNo;

    private String remark;

    private LocalDateTime createTime;
}
