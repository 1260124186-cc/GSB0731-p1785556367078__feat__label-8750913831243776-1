package com.rubber.inventory.service;

import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.InventoryTransaction;
import com.rubber.inventory.vo.InventoryTransactionVO;

import java.util.List;
import java.util.Map;

/**
 * 库存异动Service
 */
public interface InventoryTransactionService {

    /**
     * 记录一条库存异动（自动判定异常类型）
     */
    void record(InventoryTransaction transaction);

    /**
     * 分页查询库存异动
     */
    PageResult<InventoryTransactionVO> page(QueryDTO queryDTO);

    /**
     * 查询导出用的异动列表（不分页，按时间倒序，最多5000条）
     */
    List<InventoryTransactionVO> listForExport(QueryDTO queryDTO);

    /**
     * 查询某物料某批次的异动流水
     */
    List<InventoryTransactionVO> listByBatch(String itemType, Long itemId, String batchNo);

    /**
     * 查询异动涉及的操作人列表（用于筛选下拉）
     */
    List<Map<String, Object>> listOperators();
}
