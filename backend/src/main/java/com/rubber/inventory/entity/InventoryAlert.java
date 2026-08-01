package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 库存预警实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inventory_alert")
public class InventoryAlert extends BaseEntity {

    /**
     * 库存ID
     */
    private Long inventoryId;

    /**
     * 物料类型：MATERIAL-原料，PRODUCT-产品
     */
    private String itemType;

    /**
     * 物料ID
     */
    private Long itemId;

    /**
     * 预警类型：LOW_STOCK-库存不足，OVER_STOCK-库存超限，EXPIRING-即将过期
     */
    private String alertType;

    /**
     * 预警消息
     */
    private String alertMessage;

    /**
     * 是否已处理：0-未处理，1-已处理
     */
    private Integer isHandled;

    /**
     * 预警时间
     */
    private LocalDateTime alertTime;

    /**
     * 处理人ID
     */
    private Long handlerId;

    /**
     * 处理时间
     */
    private LocalDateTime handleTime;

    /**
     * 处理备注
     */
    private String handleRemark;
}
