package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final BatchService batchService;

    @GetMapping
    public Result<PageResult<InventoryVO>> page(QueryDTO queryDTO) {
        return Result.success(inventoryService.page(queryDTO));
    }

    @GetMapping("/material")
    public Result<List<Map<String, Object>>> getMaterialInventory() {
        return Result.success(inventoryService.getMaterialInventorySummary());
    }

    @GetMapping("/product")
    public Result<List<Map<String, Object>>> getProductInventory() {
        return Result.success(inventoryService.getProductInventorySummary());
    }

    @GetMapping("/warehouse/{id}")
    public Result<List<InventoryVO>> getByWarehouse(@PathVariable Long id) {
        return Result.success(inventoryService.getByWarehouse(id));
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(inventoryService.getStatistics());
    }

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
        BigDecimal unitPrice = params.get("unitPrice") != null
                ? new BigDecimal(params.get("unitPrice").toString()) : BigDecimal.ZERO;
        String direction = params.get("direction") != null
                ? params.get("direction").toString() : Constants.TXN_DIRECTION_IN;
        String remark = params.get("remark") != null
                ? params.get("remark").toString() : "手动调整库存";

        Long operatorId = user != null ? user.getId() : null;
        String operatorName = user != null ? user.getRealName() : null;

        BigDecimal beforeStock = inventoryService.getAvailableStock(
                itemType, itemId, warehouseId,
                Constants.TXN_DIRECTION_OUT.equals(direction) ? batchNo : null);

        if (Constants.TXN_DIRECTION_IN.equals(direction)) {
            inventoryService.increaseStock(itemType, itemId, warehouseId, storageLocation,
                    batchNo, quantity, unitPrice, null);

            batchService.getOrCreateBatch(
                    batchNo, itemType, itemId, warehouseId, storageLocation,
                    Constants.BATCH_SOURCE_INVENTORY_ADJUST, null, "ADJUST-" + System.currentTimeMillis(),
                    null, null, quantity, "公斤", unitPrice,
                    LocalDate.now(), null, operatorId, remark);

            batchService.recordTransaction(
                    batchNo, itemType, itemId, warehouseId, storageLocation,
                    Constants.TXN_TYPE_ADJUST_IN, Constants.TXN_DIRECTION_IN,
                    quantity, beforeStock, unitPrice,
                    Constants.BATCH_SOURCE_INVENTORY_ADJUST, null,
                    "ADJUST-" + System.currentTimeMillis(),
                    operatorId, operatorName, remark);
        } else {
            if (beforeStock.compareTo(quantity) < 0) {
                return Result.fail("调整出库数量超过当前库存: " + beforeStock);
            }
            inventoryService.decreaseStock(itemType, itemId, warehouseId, batchNo, quantity);

            batchService.getOrCreateBatch(
                    batchNo, itemType, itemId, warehouseId, storageLocation,
                    Constants.BATCH_SOURCE_INVENTORY_ADJUST, null, "ADJUST-" + System.currentTimeMillis(),
                    null, null, null, "公斤", unitPrice,
                    LocalDate.now(), null, operatorId, remark);

            batchService.recordTransaction(
                    batchNo, itemType, itemId, warehouseId, storageLocation,
                    Constants.TXN_TYPE_ADJUST_OUT, Constants.TXN_DIRECTION_OUT,
                    quantity, beforeStock, unitPrice,
                    Constants.BATCH_SOURCE_INVENTORY_ADJUST, null,
                    "ADJUST-" + System.currentTimeMillis(),
                    operatorId, operatorName, remark);
        }

        inventoryService.triggerRealtimeAlertCheck(itemType, itemId, warehouseId, batchNo);

        return Result.success();
    }

    @GetMapping("/item-batches")
    public Result<?> batchesByItem(
            @RequestParam String itemType,
            @RequestParam Long itemId,
            @RequestParam(required = false) Long warehouseId) {
        return Result.success(batchService.getBatchesByItem(itemType, itemId, warehouseId));
    }
}
