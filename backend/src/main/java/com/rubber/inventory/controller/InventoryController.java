package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.InventoryAdjustDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.BatchVO;
import com.rubber.inventory.vo.InventoryVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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
    private final BatchService batchService;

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
     * 查询物料的批次分布
     */
    @GetMapping("/batches")
    public Result<List<BatchVO>> getBatchDistribution(@RequestParam(required = false) String itemType,
                                                      @RequestParam(required = false) Long itemId,
                                                      @RequestParam(required = false) Long warehouseId,
                                                      @RequestParam(required = false) String batchStatus,
                                                      @RequestParam(required = false) Long supplierId) {
        return Result.success(batchService.listByItem(itemType, itemId, warehouseId, batchStatus, supplierId));
    }

    /**
     * 手动调整库存（支持正负方向与调整原因）
     */
    @PostMapping("/adjust")
    @OperationLog(module = "库存管理", operation = "手动调整库存")
    public Result<Void> adjustStock(@Valid @RequestBody InventoryAdjustDTO dto,
                                    @AuthenticationPrincipal SecurityUser user) {
        Long operatorId = user != null ? user.getId() : null;
        inventoryService.adjustStock(
                dto.getItemType(), dto.getItemId(), dto.getWarehouseId(),
                dto.getStorageLocation(), dto.getBatchNo(), dto.getQuantity(),
                dto.getUnitPrice(), dto.getAdjustReason(), operatorId);
        return Result.success();
    }
}
