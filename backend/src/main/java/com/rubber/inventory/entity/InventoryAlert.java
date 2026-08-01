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
     * 仓库ID
     */
    private Long warehouseId;

    /**
     * 批次号
     */
    private String batchNo;

    /**
     * 预警类型：LOW_STOCK-库存不足，OVER_STOCK-库存超限，EXPIRING-即将过期，ABNORMAL_MOVEMENT-异常异动
     */
    private String alertType;

    /**
     * 预警级别：INFO-提示，WARNING-警告，CRITICAL-严重
     */
    private String alertLevel;

    /**
     * 预警消息
     */
    private String alertMessage;

    /**
     * 触发阈值快照
     */
    private java.math.BigDecimal thresholdValue;

    /**
     * 触发时库存数量
     */
    private java.math.BigDecimal currentQuantity;

    /**
     * 预警来源：SCHEDULED-定时巡检，MANUAL-手动触发，STOCK_CHANGE-库存变动，THRESHOLD_CHANGE-阈值变更
     */
    private String source;

    /**
     * 处理状态：PENDING-待处理，PROCESSING-处理中，RESOLVED-已解决，IGNORED-已忽略
     */
    private String status;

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
     * 处理人姓名
     */
    private String handlerName;

    /**
     * 处理时间
     */
    private LocalDateTime handleTime;

    /**
     * 处理备注
     */
    private String handleRemark;
}
