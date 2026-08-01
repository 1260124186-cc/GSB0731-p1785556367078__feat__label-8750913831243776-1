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
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 预警类型：LOW_STOCK-库存不足，OVER_STOCK-库存超限，EXPIRING-即将过期，NEAR_THRESHOLD-接近阈值
     */
    private String alertType;

    /**
     * 预警来源：SCHEDULED-定时扫描，REALTIME-实时触发，MANUAL-手工
     */
    private String alertSource;

    /**
     * 预警级别：INFO-提示，WARNING-警告，CRITICAL-严重
     */
    private String alertLevel;

    /**
     * 预警消息
     */
    private String alertMessage;

    /**
     * 触发条件
     */
    private String triggerCondition;

    /**
     * 触发时当前库存快照
     */
    private BigDecimal currentStock;

    /**
     * 触发时阈值快照
     */
    private BigDecimal threshold;

    /**
     * 是否已处理：0-未处理，1-已处理（与handleStatus同步）
     */
    private Integer isHandled;

    /**
     * 处理状态：PENDING-待处理，PROCESSING-处理中，RESOLVED-已处理，IGNORED-已忽略
     */
    private String handleStatus;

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
