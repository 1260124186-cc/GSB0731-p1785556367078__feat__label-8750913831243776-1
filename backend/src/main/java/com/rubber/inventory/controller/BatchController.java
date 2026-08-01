package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.BatchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 批次追踪Controller
 */
@RestController
@RequestMapping("/batches")
@RequiredArgsConstructor
public class BatchController {

    private final BatchService batchService;

    /**
     * 分页查询批次档案
     */
    @GetMapping
    public Result<PageResult<BatchVO>> page(QueryDTO queryDTO) {
        return Result.success(batchService.page(queryDTO));
    }

    /**
     * 批次详情
     */
    @GetMapping("/{id}")
    public Result<BatchVO> detail(@PathVariable Long id) {
        return Result.success(batchService.getDetail(id));
    }

    /**
     * 查询物料的批次分布
     */
    @GetMapping("/distribution")
    public Result<List<BatchVO>> distribution(@RequestParam(required = false) String itemType,
                                              @RequestParam(required = false) Long itemId,
                                              @RequestParam(required = false) Long warehouseId,
                                              @RequestParam(required = false) String batchStatus,
                                              @RequestParam(required = false) Long supplierId) {
        return Result.success(batchService.listByItem(itemType, itemId, warehouseId, batchStatus, supplierId));
    }

    /**
     * 批次追踪链路
     */
    @GetMapping("/trace")
    public Result<BatchTraceVO> trace(@RequestParam String batchNo,
                                      @RequestParam String itemType,
                                      @RequestParam Long itemId) {
        return Result.success(batchService.getTrace(batchNo, itemType, itemId));
    }

    /**
     * 修改批次状态（冻结/解冻/标记耗尽）
     */
    @PutMapping("/{id}/status")
    @OperationLog(module = "批次管理", operation = "修改批次状态")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam String batchStatus) {
        batchService.updateStatus(id, batchStatus);
        return Result.success();
    }
}
