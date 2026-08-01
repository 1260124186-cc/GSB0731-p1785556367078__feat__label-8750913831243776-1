package com.rubber.inventory.controller;

import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.BatchTransactionQueryDTO;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.vo.BatchTransactionVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory-transactions")
@RequiredArgsConstructor
public class InventoryTransactionController {

    private final BatchService batchService;
    private final ExportService exportService;

    @GetMapping
    public Result<PageResult<BatchTransactionVO>> page(BatchTransactionQueryDTO queryDTO) {
        return Result.success(batchService.pageTransactions(queryDTO));
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long operatorId) {
        return Result.success(batchService.getTransactionStatistics(
                startDate, endDate, itemType, itemId, warehouseId, operatorId));
    }

    @GetMapping("/daily-trend")
    public Result<List<Map<String, Object>>> dailyTrend(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long operatorId) {
        return Result.success(batchService.getDailyTrend(
                startDate, endDate, itemType, itemId, warehouseId, operatorId));
    }

    @GetMapping("/type-distribution")
    public Result<List<Map<String, Object>>> typeDistribution(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long operatorId) {
        return Result.success(batchService.getTypeDistribution(
                startDate, endDate, itemType, itemId, warehouseId, operatorId));
    }

    @GetMapping("/export")
    public void export(BatchTransactionQueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        PageResult<BatchTransactionVO> pageResult = batchService.pageTransactions(queryDTO);
        exportService.exportTransactionsToExcel(pageResult.getRecords(), response);
    }
}
