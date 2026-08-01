package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.mapper.MaterialEntryMapper;
import com.rubber.inventory.mapper.ProductOutboundMapper;
import com.rubber.inventory.mapper.InventoryMapper;
import com.rubber.inventory.mapper.InventoryTransactionMapper;
import com.rubber.inventory.service.ExportService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final MaterialEntryMapper materialEntryMapper;
    private final ProductOutboundMapper productOutboundMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryTransactionMapper inventoryTransactionMapper;
    private final ExportService exportService;

    @GetMapping("/purchase")
    public Result<Map<String, Object>> purchaseReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long supplierId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
                list = materialEntryMapper.getPurchaseReport(startDate, endDate, supplierId);
            } else {
                list = materialEntryMapper.getPurchaseReport(null, null, supplierId);
            }
            if (list == null) list = new ArrayList<>();
        } catch (Exception e) {
            log.error("获取采购报表失败", e);
            list = new ArrayList<>();
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalQuantity = BigDecimal.ZERO;
        int orderCount = 0;

        for (Map<String, Object> item : list) {
            totalAmount = totalAmount.add(toBigDecimal(item.get("amount")));
            totalQuantity = totalQuantity.add(toBigDecimal(item.get("quantity")));
            orderCount += toInt(item.get("orderCount"));
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAmount", totalAmount);
        summary.put("totalQuantity", totalQuantity);
        summary.put("orderCount", orderCount);
        summary.put("avgPrice", totalQuantity.compareTo(BigDecimal.ZERO) > 0 ?
                totalAmount.divide(totalQuantity, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);

        result.put("list", list);
        result.put("summary", summary);
        result.put("chartData", generatePurchaseChartData(startDate, endDate));

        return Result.success(result);
    }

    @GetMapping("/sales")
    public Result<Map<String, Object>> salesReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long customerId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
                list = productOutboundMapper.getSalesReport(startDate, endDate, customerId);
            } else {
                list = productOutboundMapper.getSalesReport(null, null, customerId);
            }
            if (list == null) list = new ArrayList<>();
        } catch (Exception e) {
            log.error("获取销售报表失败", e);
            list = new ArrayList<>();
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalQuantity = BigDecimal.ZERO;
        int orderCount = 0;

        for (Map<String, Object> item : list) {
            totalAmount = totalAmount.add(toBigDecimal(item.get("amount")));
            totalQuantity = totalQuantity.add(toBigDecimal(item.get("quantity")));
            orderCount += toInt(item.get("orderCount"));
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAmount", totalAmount);
        summary.put("totalQuantity", totalQuantity);
        summary.put("orderCount", orderCount);
        summary.put("avgPrice", totalQuantity.compareTo(BigDecimal.ZERO) > 0 ?
                totalAmount.divide(totalQuantity, 2, RoundingMode.HALF_UP) : BigDecimal.ZERO);

        result.put("list", list);
        result.put("summary", summary);
        result.put("chartData", generateSalesChartData(startDate, endDate));

        return Result.success(result);
    }

    @GetMapping("/turnover")
    public Result<Map<String, Object>> turnoverReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            list = inventoryMapper.getTurnoverReport();
            if (list == null) list = new ArrayList<>();
        } catch (Exception e) {
            log.error("获取周转报表失败", e);
            list = new ArrayList<>();
        }

        BigDecimal totalValue = BigDecimal.ZERO;
        BigDecimal totalQuantity = BigDecimal.ZERO;

        for (Map<String, Object> item : list) {
            totalValue = totalValue.add(toBigDecimal(item.get("amount")));
            totalQuantity = totalQuantity.add(toBigDecimal(item.get("quantity")));
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAmount", totalValue);
        summary.put("totalQuantity", totalQuantity);
        summary.put("orderCount", list.size());
        summary.put("avgPrice", BigDecimal.ZERO);

        result.put("list", list);
        result.put("summary", summary);
        result.put("chartData", Collections.emptyList());

        return Result.success(result);
    }

    @GetMapping("/profit")
    public Result<Map<String, Object>> profitReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
                list = productOutboundMapper.getProfitReport(startDate, endDate);
            } else {
                list = productOutboundMapper.getProfitReport(null, null);
            }
            if (list == null) list = new ArrayList<>();
        } catch (Exception e) {
            log.error("获取毛利报表失败", e);
            list = new ArrayList<>();
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalQuantity = BigDecimal.ZERO;

        for (Map<String, Object> item : list) {
            totalAmount = totalAmount.add(toBigDecimal(item.get("amount")));
            totalCost = totalCost.add(toBigDecimal(item.get("cost")));
            totalQuantity = totalQuantity.add(toBigDecimal(item.get("quantity")));
        }

        BigDecimal profit = totalAmount.subtract(totalCost);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAmount", totalAmount);
        summary.put("totalQuantity", totalQuantity);
        summary.put("orderCount", list.size());
        summary.put("profit", profit);
        summary.put("avgPrice", BigDecimal.ZERO);

        result.put("list", list);
        result.put("summary", summary);
        result.put("chartData", generateProfitChartData(startDate, endDate));

        return Result.success(result);
    }

    @GetMapping("/stock-movement")
    public Result<Map<String, Object>> stockMovementReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) Long operatorId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            list = inventoryTransactionMapper.getMovementReport(startDate, endDate, itemType, itemId, warehouseId, bizType, operatorId);
            if (list == null) list = new ArrayList<>();
        } catch (Exception e) {
            log.error("获取库存异动分析失败", e);
            list = new ArrayList<>();
        }

        BigDecimal totalIn = BigDecimal.ZERO;
        BigDecimal totalOut = BigDecimal.ZERO;
        int transCount = 0;
        int abnormalCount = 0;

        for (Map<String, Object> item : list) {
            totalIn = totalIn.add(toBigDecimal(item.get("inQty")));
            totalOut = totalOut.add(toBigDecimal(item.get("outQty")));
            transCount += toInt(item.get("transCount"));
            abnormalCount += toInt(item.get("abnormalCount"));
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalIn", totalIn);
        summary.put("totalOut", totalOut);
        summary.put("transCount", transCount);
        summary.put("abnormalCount", abnormalCount);
        summary.put("itemCount", list.size());

        result.put("list", list);
        result.put("summary", summary);
        result.put("chartData", generateMovementChartData(startDate, endDate, itemType, itemId, warehouseId, bizType, operatorId));

        return Result.success(result);
    }

    /**
     * 导出库存异动分析Excel（与报表页查询口径一致）
     */
    @GetMapping("/stock-movement/export/excel")
    @OperationLog(module = "统计报表", operation = "导出库存异动分析Excel")
    public void exportStockMovement(@RequestParam(required = false) String startDate,
                                    @RequestParam(required = false) String endDate,
                                    @RequestParam(required = false) String itemType,
                                    @RequestParam(required = false) Long itemId,
                                    @RequestParam(required = false) Long warehouseId,
                                    @RequestParam(required = false) String bizType,
                                    @RequestParam(required = false) Long operatorId,
                                    HttpServletResponse response) {
        List<Map<String, Object>> list;
        try {
            list = inventoryTransactionMapper.getMovementReport(startDate, endDate, itemType, itemId, warehouseId, bizType, operatorId);
            if (list == null) list = new ArrayList<>();
        } catch (Exception e) {
            log.error("导出库存异动分析失败", e);
            list = new ArrayList<>();
        }
        exportService.exportStockMovementToExcel(list, response);
    }

    // 生成库存异动图表数据 - 基于真实数据
    private List<Map<String, Object>> generateMovementChartData(String startDate, String endDate, String itemType,
                                                                Long itemId, Long warehouseId, String bizType, Long operatorId) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return inventoryTransactionMapper.getDailyMovement(start.toString(), end.toString(), itemType, itemId, warehouseId, bizType, operatorId);
        } catch (Exception e) {
            log.error("生成库存异动图表数据失败", e);
            return Collections.emptyList();
        }
    }

    // 生成采购图表数据 - 基于真实数据
    private List<Map<String, Object>> generatePurchaseChartData(String startDate, String endDate) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return materialEntryMapper.getDailyPurchaseAmount(start.toString(), end.toString());
        } catch (Exception e) {
            log.error("生成采购图表数据失败", e);
            return Collections.emptyList();
        }
    }

    // 生成销售图表数据 - 基于真实数据
    private List<Map<String, Object>> generateSalesChartData(String startDate, String endDate) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return productOutboundMapper.getDailySalesAmount(start.toString(), end.toString());
        } catch (Exception e) {
            log.error("生成销售图表数据失败", e);
            return Collections.emptyList();
        }
    }

    // 生成毛利图表数据 - 基于真实数据
    private List<Map<String, Object>> generateProfitChartData(String startDate, String endDate) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return productOutboundMapper.getDailyProfitAmount(start.toString(), end.toString());
        } catch (Exception e) {
            log.error("生成毛利图表数据失败", e);
            return Collections.emptyList();
        }
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        return new BigDecimal(value.toString());
    }

    private int toInt(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.parseInt(value.toString());
    }
}
