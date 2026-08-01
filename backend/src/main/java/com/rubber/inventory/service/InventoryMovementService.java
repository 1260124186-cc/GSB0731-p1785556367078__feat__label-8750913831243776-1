package com.rubber.inventory.service;

import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.MovementContext;
import com.rubber.inventory.dto.MovementQueryDTO;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.InventoryMovementVO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 库存异动流水Service接口
 */
public interface InventoryMovementService {

    /**
     * 记录一笔库存异动流水（供出入库、调整调用）
     */
    void recordMovement(String itemType, Long itemId, Long warehouseId, String storageLocation, String batchNo,
                        String direction, BigDecimal quantity, BigDecimal beforeQty, BigDecimal afterQty,
                        BigDecimal unitPrice, MovementContext context);

    /**
     * 分页查询异动流水
     */
    PageResult<InventoryMovementVO> page(MovementQueryDTO queryDTO);

    /**
     * 查询异动流水列表（用于导出，不分页）
     */
    List<InventoryMovementVO> list(MovementQueryDTO queryDTO);

    /**
     * 批次追踪：批次头 + 出入库/调整链路 + 当前分布
     * 可选按仓库/仓位收窄口径
     */
    BatchTraceVO getBatchTrace(String itemType, Long itemId, String batchNo, Long warehouseId, String storageLocation);

    /**
     * 库存异动分析：返回 list + summary + chartData
     */
    Map<String, Object> analyze(MovementQueryDTO queryDTO);

    /**
     * 查询异动流水中出现过的操作人（用于操作人筛选下拉）
     */
    List<Map<String, Object>> getOperators();
}
