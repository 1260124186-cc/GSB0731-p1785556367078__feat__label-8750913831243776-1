package com.rubber.inventory.controller;

import com.rubber.inventory.common.Result;
import com.rubber.inventory.mapper.MaterialEntryMapper;
import com.rubber.inventory.mapper.ProductOutboundMapper;
import com.rubber.inventory.mapper.InventoryMapper;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.vo.MovementAnalysisVO;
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
    private final InventoryMovementService inventoryMovementService;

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

    /**
     * 库存异动分析报表（复用 list/summary/chartData 结构）
     */
    @GetMapping("/movement")
    public Result<Map<String, Object>> movementReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String changeType,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String batchStatus) {

        Map<String, Object> result = new HashMap<>();
        com.rubber.inventory.dto.QueryDTO queryDTO = new com.rubber.inventory.dto.QueryDTO();
        if (startDate != null && !startDate.isEmpty()) queryDTO.setStartDate(LocalDate.parse(startDate));
        if (endDate != null && !endDate.isEmpty()) queryDTO.setEndDate(LocalDate.parse(endDate));
        queryDTO.setItemType(itemType);
        queryDTO.setWarehouseId(warehouseId);
        queryDTO.setBizType(bizType);
        queryDTO.setChangeType(changeType);
        queryDTO.setOperatorId(operatorId);
        queryDTO.setBatchNo(batchNo);
        queryDTO.setSupplierId(supplierId);
        queryDTO.setBatchStatus(batchStatus);

        MovementAnalysisVO analysis = inventoryMovementService.analysis(queryDTO);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAmount", analysis.getNetChange());
        summary.put("totalQuantity", analysis.getTotalInQuantity());
        summary.put("orderCount", analysis.getTotalMovements());
        summary.put("avgPrice", analysis.getNetChange());
        summary.put("abnormalCount", analysis.getAbnormalCount());
        summary.put("duplicateCount", analysis.getDuplicateCount());
        summary.put("manualCount", analysis.getManualCount());
        summary.put("totalInQuantity", analysis.getTotalInQuantity());
        summary.put("totalOutQuantity", analysis.getTotalOutQuantity());

        result.put("list", analysis.getByItem());
        result.put("summary", summary);
        result.put("chartData", analysis.getTrend());
        result.put("byBizType", analysis.getByBizType());
        result.put("byChangeType", analysis.getByChangeType());
        result.put("byWarehouse", analysis.getByWarehouse());
        result.put("byOperator", analysis.getByOperator());

        return Result.success(result);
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
