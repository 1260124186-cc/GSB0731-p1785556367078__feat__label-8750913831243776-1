package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.vo.InventoryMovementVO;
import com.rubber.inventory.vo.MovementAnalysisVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * 库存异动Controller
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
    public Result<PageResult<InventoryMovementVO>> page(QueryDTO queryDTO) {
        return Result.success(inventoryMovementService.page(queryDTO));
    }

    /**
     * 异动分析（汇总+趋势+分布）
     */
    @GetMapping("/analysis")
    public Result<MovementAnalysisVO> analysis(QueryDTO queryDTO) {
        return Result.success(inventoryMovementService.analysis(queryDTO));
    }

    /**
     * 按日趋势
     */
    @GetMapping("/trend")
    public Result<List<Map<String, Object>>> trend(@RequestParam(required = false) String startDate,
                                                   @RequestParam(required = false) String endDate,
                                                   @RequestParam(required = false) String itemType,
                                                   @RequestParam(required = false) Long warehouseId) {
        LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
        LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
        return Result.success(inventoryMovementService.trend(
                start.atStartOfDay(), end.atTime(LocalTime.MAX), itemType, warehouseId));
    }

    /**
     * 按批次查询异动（追踪链路）
     */
    @GetMapping("/batch")
    public Result<List<InventoryMovementVO>> byBatch(@RequestParam String batchNo,
                                                     @RequestParam String itemType,
                                                     @RequestParam Long itemId) {
        return Result.success(inventoryMovementService.listByBatch(batchNo, itemType, itemId));
    }

    /**
     * 操作人下拉列表（从异动记录中聚合）
     */
    @GetMapping("/operators")
    public Result<List<Map<String, Object>>> operators() {
        return Result.success(inventoryMovementService.listOperators());
    }

    /**
     * 导出异动流水Excel
     */
    @GetMapping("/export/excel")
    @OperationLog(module = "库存异动", operation = "导出异动Excel")
    public void exportExcel(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        PageResult<InventoryMovementVO> result = inventoryMovementService.page(queryDTO);
        exportService.exportMovementsToExcel(result.getRecords(), response);
    }
}
