package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.Inventory;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.InventoryVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 库存Service接口
 */
public interface InventoryService extends IService<Inventory> {

    /**
     * 分页查询库存
     */
    PageResult<InventoryVO> page(QueryDTO queryDTO);

    /**
     * 查询原料库存汇总
     */
    List<Map<String, Object>> getMaterialInventorySummary();

    /**
     * 查询产品库存汇总
     */
    List<Map<String, Object>> getProductInventorySummary();

    /**
     * 按仓库查询库存
     */
    List<InventoryVO> getByWarehouse(Long warehouseId);

    /**
     * 获取可用库存
     */
    BigDecimal getAvailableStock(String itemType, Long itemId, Long warehouseId, String batchNo);

    /**
     * 增加库存
     */
    void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                       String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays);

    /**
     * 增加库存（带业务上下文，记录库存异动）
     *
     * @param changeType 异动类型：IN-入库，ADJUST-人工调整
     * @param bizType    库存来源：MATERIAL_ENTRY / PRODUCT_OUTBOUND / MANUAL_ADJUST
     */
    void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                       String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays,
                       String changeType, String bizType, Long bizId, String bizNo, String remark);

    /**
     * 减少库存
     */
    void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity);

    /**
     * 减少库存（带业务上下文，记录库存异动）
     */
    void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity,
                       String bizType, Long bizId, String bizNo, String remark);

    /**
     * 严格按指定仓库批次减少库存（带业务上下文，记录库存异动）。
     * 不做跨批次FIFO兜底：批次不存在、已冻结或数量不足时直接抛异常，
     * 保证业务单据批次与真实扣减批次一致。
     */
    void decreaseStockStrict(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity,
                             String bizType, Long bizId, String bizNo, String remark);

    /**
     * 手动调整库存（真正的调整单，可增可减）。
     * direction=IN：增加库存（可新建批次）；direction=OUT：严格按所选批次减少，
     * 批次不存在、已冻结或数量不足时直接拦截。异动按 ADJUST 类型带符号落账（正-增，负-减）。
     */
    void adjustStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                     String batchNo, BigDecimal quantity, BigDecimal unitPrice, String direction, String remark);

    /**
     * 修改批次状态（NORMAL-正常，FROZEN-冻结；冻结批次禁止出库）
     */
    void updateBatchStatus(Long inventoryId, String batchStatus);

    /**
     * 批次追踪：聚合某物料某批次的库存分布、出入库单据、异动流水与关联预警
     */
    BatchTraceVO getBatchTrace(String itemType, Long itemId, String batchNo);

    /**
     * 获取库存统计
     */
    Map<String, Object> getStatistics();

    /**
     * 检查库存预警（定时任务，来源为 SCHEDULED）
     */
    void checkInventoryAlerts();

    /**
     * 检查库存预警
     *
     * @param alertSource 预警来源：SCHEDULED-定时检测，MANUAL-手动检测
     */
    void checkInventoryAlerts(String alertSource);
}
