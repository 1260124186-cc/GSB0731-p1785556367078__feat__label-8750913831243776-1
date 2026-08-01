package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 产品出库实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_product_outbound")
public class ProductOutbound extends BaseEntity {

    /**
     * 出库单号
     */
    private String outboundNo;

    /**
     * 产品ID
     */
    private Long productId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 数量
     */
    private BigDecimal quantity;

    /**
     * 单位
     */
    private String unit;

    /**
     * 单价
     */
    private BigDecimal unitPrice;

    /**
     * 总金额
     */
    private BigDecimal totalAmount;

    /**
     * 客户ID
     */
    private Long customerId;

    /**
     * 发出地
     */
    private String destination;

    /**
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 库位编号
     */
    private String storageLocation;

    /**
     * 出库日期
     */
    private LocalDate outboundDate;

    /**
     * 运输方式
     */
    private String transportMethod;

    /**
     * 承运商
     */
    private String transporter;

    /**
     * 运单号
     */
    private String trackingNo;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 备注
     */
    private String remark;
}
