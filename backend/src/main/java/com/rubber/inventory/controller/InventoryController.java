package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.MovementContext;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
     * 手动调整库存（入库）
     */
    @PostMapping("/adjust")
    @OperationLog(module = "库存管理", operation = "手动调整库存")
    public Result<Void> adjustStock(@RequestBody Map<String, Object> params,
                                    @AuthenticationPrincipal SecurityUser user) {
        String itemType = (String) params.get("itemType");
        Long itemId = Long.valueOf(params.get("itemId").toString());
        Long warehouseId = Long.valueOf(params.get("warehouseId").toString());
        String storageLocation = (String) params.get("storageLocation");
        String batchNo = (String) params.get("batchNo");
        BigDecimal quantity = new BigDecimal(params.get("quantity").toString());
        BigDecimal unitPrice = new BigDecimal(params.get("unitPrice").toString());

        MovementContext context = new MovementContext(
                Constants.MOVEMENT_TYPE_ADJUST, Constants.MOVEMENT_TYPE_ADJUST,
                null, null, user != null ? user.getId() : null, "手动调整入库");
        inventoryService.increaseStock(itemType, itemId, warehouseId, storageLocation, batchNo, quantity, unitPrice, null, context);
        return Result.success();
    }
}
