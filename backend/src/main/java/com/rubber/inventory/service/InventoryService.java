package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.MovementContext;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.Inventory;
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
     * 增加库存（带异动上下文，记录流水并实时预警）
     */
    void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                       String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays,
                       MovementContext context);

    /**
     * 减少库存
     */
    void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity);

    /**
     * 减少库存（带异动上下文，记录流水并实时预警）
     */
    void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity,
                       MovementContext context);

    /**
     * 获取库存统计
     */
    Map<String, Object> getStatistics();

    /**
     * 检查库存预警
     */
    void checkInventoryAlerts();
}
