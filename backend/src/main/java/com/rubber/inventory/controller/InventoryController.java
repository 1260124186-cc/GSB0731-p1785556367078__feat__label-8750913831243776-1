package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.service.InventoryTransactionService;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.InventoryTransactionVO;
import com.rubber.inventory.vo.InventoryVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 库存管理控制器
 */
@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final InventoryTransactionService inventoryTransactionService;
    private final ExportService exportService;

    /**
     * 分页查询库存列表
     */
    @GetMapping
    public Result<PageResult<InventoryVO>> page(QueryDTO queryDTO) {
        return Result.success(inventoryService.page(queryDTO));
    }

    /**
     * 原料库存查询
     */
    @GetMapping("/material")
    public Result<List<Map<String, Object>>> getMaterialInventory() {
        return Result.success(inventoryService.getMaterialInventorySummary());
    }

    /**
     * 产品库存查询
     */
    @GetMapping("/product")
    public Result<List<Map<String, Object>>> getProductInventory() {
        return Result.success(inventoryService.getProductInventorySummary());
    }

    /**
     * 按仓库查询库存
     */
    @GetMapping("/warehouse/{id}")
    public Result<List<InventoryVO>> getByWarehouse(@PathVariable Long id) {
        return Result.success(inventoryService.getByWarehouse(id));
    }

    /**
     * 库存统计汇总
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(inventoryService.getStatistics());
    }

    /**
     * 批次追踪：批次库存分布、出入库单据、异动流水、关联预警
     */
    @GetMapping("/batch-trace")
    public Result<BatchTraceVO> batchTrace(@RequestParam String itemType,
                                           @RequestParam Long itemId,
                                           @RequestParam String batchNo) {
        return Result.success(inventoryService.getBatchTrace(itemType, itemId, batchNo));
    }

    /**
     * 修改批次状态（NORMAL-正常，FROZEN-冻结）
     */
    @PutMapping("/{id}/batch-status")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    @OperationLog(module = "库存管理", operation = "修改批次状态")
    public Result<Void> updateBatchStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        inventoryService.updateBatchStatus(id, body.get("batchStatus"));
        return Result.success();
    }

    /**
     * 分页查询库存异动
     */
    @GetMapping("/transactions")
    public Result<PageResult<InventoryTransactionVO>> transactions(QueryDTO queryDTO) {
        return Result.success(inventoryTransactionService.page(queryDTO));
    }

    /**
     * 库存异动涉及的操作人列表（筛选下拉用）
     */
    @GetMapping("/transactions/operators")
    public Result<List<Map<String, Object>>> transactionOperators() {
        return Result.success(inventoryTransactionService.listOperators());
    }

    /**
     * 导出库存异动Excel
     */
    @GetMapping("/transactions/export/excel")
    @OperationLog(module = "库存管理", operation = "导出库存异动Excel")
    public void exportTransactions(QueryDTO queryDTO, HttpServletResponse response) {
        List<InventoryTransactionVO> list = inventoryTransactionService.listForExport(queryDTO);
        exportService.exportInventoryTransactionsToExcel(list, response);
    }

    /**
     * 手动调整库存（direction=IN 增加 / OUT 减少，严格按批次落账）
     */
    @PostMapping("/adjust")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    @OperationLog(module = "库存管理", operation = "手动调整库存")
    public Result<Void> adjustStock(@RequestBody Map<String, Object> params) {
        String itemType = (String) params.get("itemType");
        Long itemId = Long.valueOf(params.get("itemId").toString());
        Long warehouseId = Long.valueOf(params.get("warehouseId").toString());
        String storageLocation = (String) params.get("storageLocation");
        String batchNo = (String) params.get("batchNo");
        BigDecimal quantity = new BigDecimal(params.get("quantity").toString());
        BigDecimal unitPrice = params.get("unitPrice") != null ? new BigDecimal(params.get("unitPrice").toString()) : BigDecimal.ZERO;
        String direction = (String) params.get("direction");
        String remark = (String) params.get("remark");

        inventoryService.adjustStock(itemType, itemId, warehouseId, storageLocation, batchNo, quantity, unitPrice, direction, remark);
        return Result.success();
    }
}
