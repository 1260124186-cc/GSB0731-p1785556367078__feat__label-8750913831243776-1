package com.rubber.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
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
     * 仓库ID（低库存/超限按仓库生成，临期取批次所在仓库）
     */
    private Long warehouseId;

    /**
     * 批次号（临期预警按批次生成）
     */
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

    /**
     * 触发条件
     */
    private String triggerCondition;

    /**
     * 触发时当前库存
     */
    private BigDecimal currentQuantity;

    /**
     * 触发阈值
     */
    private BigDecimal thresholdValue;

    /**
     * 预警消息
     */
    private String alertMessage;

    /**
     * 处理状态：0-未处理，1-已处理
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
