package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.vo.BatchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService batchService;

    @GetMapping
    public Result<PageResult<BatchVO>> page(
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String batchStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        return Result.success(batchService.pageBatches(itemType, itemId, warehouseId, batchStatus, keyword, current, size));
    }

    @GetMapping("/{batchNo}")
    public Result<BatchVO> detail(@PathVariable String batchNo) {
        return Result.success(batchService.getBatchDetail(batchNo));
    }

    @GetMapping("/{batchNo}/transactions")
    public Result<List<Map<String, Object>>> transactions(@PathVariable String batchNo) {
        return Result.success(batchService.getBatchTransactions(batchNo));
    }

    @GetMapping("/by-item")
    public Result<List<BatchVO>> byItem(
            @RequestParam String itemType,
            @RequestParam Long itemId,
            @RequestParam(required = false) Long warehouseId) {
        return Result.success(batchService.getBatchesByItem(itemType, itemId, warehouseId));
    }

    @PutMapping("/{id}/status")
    @OperationLog(module = "批次管理", operation = "更新批次状态")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        batchService.updateBatchStatus(id, body.get("status"), null, body.get("remark"));
        return Result.success();
    }
}
