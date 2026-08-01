package com.rubber.inventory.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 批次追踪VO：批次头 + 出入库/调整链路 + 当前分布
 */
@Data
public class BatchTraceVO {

    /** 批次号 */
    private String batchNo;

    /** 物料类型 */
    private String itemType;

    /** 物料ID */
    private Long itemId;

    /** 物料编号 */
    private String itemCode;

    /** 物料名称 */
    private String itemName;

    /** 规格 */
    private String spec;

    /** 单位 */
    private String unit;

    /** 供应商名称（原料批次） */
    private String supplierName;

    /** 首次入库时间 */
    private LocalDate firstEntryDate;

    /** 生产日期 */
    private LocalDate productionDate;

    /** 过期日期 */
    private LocalDate expiryDate;

    /** 批次状态：NORMAL/NEAR_EXPIRY/EXPIRED/DEPLETED */
    private String batchStatus;

    /** 累计入库数量 */
    private BigDecimal totalInQuantity;

    /** 累计出库数量 */
    private BigDecimal totalOutQuantity;

    /** 当前库存数量 */
    private BigDecimal currentQuantity;

    /** 是否存在未处理预警 */
    private Boolean hasAlert;

    /** 是否存在异常异动 */
    private Boolean hasAnomaly;

    /** 异动链路（入库/出库/调整流水，按时间升序） */
    private List<InventoryMovementVO> movements;

    /** 当前库存分布（各仓库/库位） */
    private List<InventoryVO> distribution;
}
