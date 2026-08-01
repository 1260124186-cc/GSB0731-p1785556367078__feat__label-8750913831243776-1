package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.StockDeductionDetail;
import com.rubber.inventory.entity.Inventory;
import com.rubber.inventory.vo.InventoryVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface InventoryService extends IService<Inventory> {

    PageResult<InventoryVO> page(QueryDTO queryDTO);

    List<Map<String, Object>> getMaterialInventorySummary();

    List<Map<String, Object>> getProductInventorySummary();

    List<InventoryVO> getByWarehouse(Long warehouseId);

    BigDecimal getAvailableStock(String itemType, Long itemId, Long warehouseId, String batchNo);

    void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                       String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays);

    void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity);

    List<StockDeductionDetail> decreaseStockWithDetails(String itemType, Long itemId, Long warehouseId,
                                                         String batchNo, BigDecimal quantity);

    Map<String, Object> getStatistics();

    void checkInventoryAlerts();

    void triggerRealtimeAlertCheck(String itemType, Long itemId, Long warehouseId, String batchNo);
}
