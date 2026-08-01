package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.MovementQueryDTO;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.InventoryMovementVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 库存异动流水控制器（异动查询 / 批次追踪 / 异动分析 / 导出）
 */
@RestController
@RequestMapping("/inventory-movements")
@RequiredArgsConstructor
public class InventoryMovementController {

    private final InventoryMovementService inventoryMovementService;
    private final ExportService exportService;

    /**
     * 分页查询异动流水
     */
    @GetMapping
    public Result<PageResult<InventoryMovementVO>> page(MovementQueryDTO queryDTO) {
        return Result.success(inventoryMovementService.page(queryDTO));
    }

    /**
     * 批次追踪：批次头 + 出入库/调整链路 + 当前分布
     */
    @GetMapping("/batch-trace")
    public Result<BatchTraceVO> batchTrace(@RequestParam String itemType,
                                           @RequestParam Long itemId,
                                           @RequestParam String batchNo,
                                           @RequestParam(required = false) Long warehouseId,
                                           @RequestParam(required = false) String storageLocation) {
        return Result.success(inventoryMovementService.getBatchTrace(itemType, itemId, batchNo, warehouseId, storageLocation));
    }

    /**
     * 库存异动分析：list + summary + chartData
     */
    @GetMapping("/analyze")
    public Result<Map<String, Object>> analyze(MovementQueryDTO queryDTO) {
        return Result.success(inventoryMovementService.analyze(queryDTO));
    }

    /**
     * 异动操作人下拉（异动分析操作人筛选）
     */
    @GetMapping("/operators")
    public Result<List<Map<String, Object>>> operators() {
        return Result.success(inventoryMovementService.getOperators());
    }

    /**
     * 导出异动流水到Excel
     */
    @GetMapping("/export/excel")
    @OperationLog(module = "库存管理", operation = "导出库存异动Excel")
    public void exportExcel(MovementQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        List<InventoryMovementVO> list = inventoryMovementService.list(queryDTO);
        exportService.exportInventoryMovementsToExcel(list, response);
    }

    /**
     * 导出异动流水到PDF
     */
    @GetMapping("/export/pdf")
    @OperationLog(module = "库存管理", operation = "导出库存异动PDF")
    public void exportPdf(MovementQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        List<InventoryMovementVO> list = inventoryMovementService.list(queryDTO);
        exportService.exportInventoryMovementsToPdf(list, response);
    }
}
