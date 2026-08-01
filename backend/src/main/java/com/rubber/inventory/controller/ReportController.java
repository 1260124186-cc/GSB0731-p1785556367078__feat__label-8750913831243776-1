package com.rubber.inventory.controller;

import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.mapper.InventoryMapper;
import com.rubber.inventory.mapper.MaterialEntryMapper;
import com.rubber.inventory.mapper.ProductOutboundMapper;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.MaterialEntryService;
import com.rubber.inventory.service.ProductOutboundService;
import com.rubber.inventory.vo.MaterialEntryVO;
import com.rubber.inventory.vo.ProductOutboundVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final MaterialEntryMapper materialEntryMapper;
    private final ProductOutboundMapper productOutboundMapper;
    private final InventoryMapper inventoryMapper;
    private final BatchService batchService;
    private final MaterialEntryService materialEntryService;
    private final ProductOutboundService productOutboundService;
    private final ExportService exportService;

    @GetMapping("/purchase")
    public Result<Map<String, Object>> purchaseReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long operatorId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            list = materialEntryMapper.getPurchaseReport(startDate, endDate, supplierId, warehouseId, itemId, operatorId);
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
        result.put("chartData", generatePurchaseChartData(startDate, endDate, warehouseId, itemId, operatorId));

        return Result.success(result);
    }

    @GetMapping("/sales")
    public Result<Map<String, Object>> salesReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long operatorId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            list = productOutboundMapper.getSalesReport(startDate, endDate, customerId, warehouseId, itemId, operatorId);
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
        result.put("chartData", generateSalesChartData(startDate, endDate, warehouseId, itemId, operatorId));

        return Result.success(result);
    }

    @GetMapping("/turnover")
    public Result<Map<String, Object>> turnoverReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            list = inventoryMapper.getTurnoverReport(warehouseId, itemType, itemId);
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
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long operatorId) {

        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        try {
            list = productOutboundMapper.getProfitReport(startDate, endDate, warehouseId, itemId, operatorId);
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
        result.put("chartData", generateProfitChartData(startDate, endDate, warehouseId, itemId, operatorId));

        return Result.success(result);
    }

    // ============== 聚合报表导出 ==============

    @GetMapping("/purchase/export")
    public void exportPurchaseReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long operatorId,
            HttpServletResponse response) throws IOException {
        List<Map<String, Object>> list = materialEntryMapper.getPurchaseReport(
                startDate, endDate, supplierId, warehouseId, itemId, operatorId);
        if (list == null) list = Collections.emptyList();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("原料采购统计");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            String[] headers = {"原料名称", "供应商", "采购数量", "采购金额", "入库单数"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 5000);
            }
            int rowNum = 1;
            for (Map<String, Object> item : list) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, str(item.get("itemName")), dataStyle);
                createCell(row, 1, str(item.get("supplierName")), dataStyle);
                createCell(row, 2, str(item.get("quantity")), dataStyle);
                createCell(row, 3, str(item.get("amount")), dataStyle);
                createCell(row, 4, str(item.get("orderCount")), dataStyle);
            }
            writeExcel(response, workbook, "原料采购统计");
        }
    }

    @GetMapping("/sales/export")
    public void exportSalesReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long operatorId,
            HttpServletResponse response) throws IOException {
        List<Map<String, Object>> list = productOutboundMapper.getSalesReport(
                startDate, endDate, customerId, warehouseId, itemId, operatorId);
        if (list == null) list = Collections.emptyList();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("产品销售统计");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            String[] headers = {"产品名称", "客户", "销售数量", "销售金额", "出库单数"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 5000);
            }
            int rowNum = 1;
            for (Map<String, Object> item : list) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, str(item.get("itemName")), dataStyle);
                createCell(row, 1, str(item.get("customerName")), dataStyle);
                createCell(row, 2, str(item.get("quantity")), dataStyle);
                createCell(row, 3, str(item.get("amount")), dataStyle);
                createCell(row, 4, str(item.get("orderCount")), dataStyle);
            }
            writeExcel(response, workbook, "产品销售统计");
        }
    }

    @GetMapping("/turnover/export")
    public void exportTurnoverReport(
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            HttpServletResponse response) throws IOException {
        List<Map<String, Object>> list = inventoryMapper.getTurnoverReport(warehouseId, itemType, itemId);
        if (list == null) list = Collections.emptyList();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("库存周转分析");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            String[] headers = {"物料名称", "物料类型", "库存数量", "库存金额", "周转率"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 5000);
            }
            int rowNum = 1;
            for (Map<String, Object> item : list) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, str(item.get("itemName")), dataStyle);
                String type = "MATERIAL".equals(str(item.get("itemType"))) ? "原料" : "产品";
                createCell(row, 1, type, dataStyle);
                createCell(row, 2, str(item.get("quantity")), dataStyle);
                createCell(row, 3, str(item.get("amount")), dataStyle);
                createCell(row, 4, str(item.get("turnoverRate")), dataStyle);
            }
            writeExcel(response, workbook, "库存周转分析");
        }
    }

    @GetMapping("/profit/export")
    public void exportProfitReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long operatorId,
            HttpServletResponse response) throws IOException {
        List<Map<String, Object>> list = productOutboundMapper.getProfitReport(
                startDate, endDate, warehouseId, itemId, operatorId);
        if (list == null) list = Collections.emptyList();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("毛利分析");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            String[] headers = {"产品名称", "销售数量", "销售金额", "销售成本", "毛利", "毛利率"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 5000);
            }
            int rowNum = 1;
            for (Map<String, Object> item : list) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, str(item.get("itemName")), dataStyle);
                createCell(row, 1, str(item.get("quantity")), dataStyle);
                createCell(row, 2, str(item.get("amount")), dataStyle);
                createCell(row, 3, str(item.get("cost")), dataStyle);
                createCell(row, 4, str(item.get("profit")), dataStyle);
                Object rate = item.get("profitRate");
                createCell(row, 5, rate == null ? "" : new BigDecimal(rate.toString()).multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP) + "%", dataStyle);
            }
            writeExcel(response, workbook, "毛利分析");
        }
    }

    /**
     * 采购明细导出（复用列表导出）
     */
    @GetMapping("/purchase/detail/export")
    public void exportPurchaseDetail(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        List<MaterialEntryVO> records = materialEntryService.page(queryDTO).getRecords();
        exportService.exportMaterialEntriesToExcel(records, response);
    }

    /**
     * 销售明细导出（复用列表导出）
     */
    @GetMapping("/sales/detail/export")
    public void exportSalesDetail(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        List<ProductOutboundVO> records = productOutboundService.page(queryDTO).getRecords();
        exportService.exportProductOutboundsToExcel(records, response);
    }

    // 生成采购图表数据 - 基于真实数据
    private List<Map<String, Object>> generatePurchaseChartData(String startDate, String endDate,
                                                                 Long warehouseId, Long itemId, Long operatorId) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return materialEntryMapper.getDailyPurchaseAmount(start.toString(), end.toString(), warehouseId, itemId, operatorId);
        } catch (Exception e) {
            log.error("生成采购图表数据失败", e);
            return Collections.emptyList();
        }
    }

    // 生成销售图表数据 - 基于真实数据
    private List<Map<String, Object>> generateSalesChartData(String startDate, String endDate,
                                                              Long warehouseId, Long itemId, Long operatorId) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return productOutboundMapper.getDailySalesAmount(start.toString(), end.toString(), warehouseId, itemId, operatorId);
        } catch (Exception e) {
            log.error("生成销售图表数据失败", e);
            return Collections.emptyList();
        }
    }

    // 生成毛利图表数据 - 基于真实数据
    private List<Map<String, Object>> generateProfitChartData(String startDate, String endDate,
                                                               Long warehouseId, Long itemId, Long operatorId) {
        try {
            LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : LocalDate.now().minusDays(30);
            LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : LocalDate.now();
            return productOutboundMapper.getDailyProfitAmount(start.toString(), end.toString(), warehouseId, itemId, operatorId);
        } catch (Exception e) {
            log.error("生成毛利图表数据失败", e);
            return Collections.emptyList();
        }
    }

    @GetMapping("/transactions")
    public Result<Map<String, Object>> transactionReport(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String itemType,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long operatorId) {

        Map<String, Object> result = new HashMap<>();
        LocalDate start = (startDate != null && !startDate.isEmpty()) ? LocalDate.parse(startDate) : null;
        LocalDate end = (endDate != null && !endDate.isEmpty()) ? LocalDate.parse(endDate) : null;

        try {
            Map<String, Object> stats = batchService.getTransactionStatistics(start, end, itemType, itemId, warehouseId, operatorId);
            List<Map<String, Object>> trend = batchService.getDailyTrend(start, end, itemType, itemId, warehouseId, operatorId);
            List<Map<String, Object>> distribution = batchService.getTypeDistribution(start, end, itemType, itemId, warehouseId, operatorId);

            result.put("chartData", trend);
            result.put("distribution", distribution);
            result.put("list", distribution);

            Map<String, Object> summary = new HashMap<>();
            summary.put("totalCount", stats.get("totalCount"));
            summary.put("totalInQuantity", stats.get("totalInQuantity"));
            summary.put("totalOutQuantity", stats.get("totalOutQuantity"));
            summary.put("netQuantity", stats.get("netQuantity"));
            summary.put("abnormalCount", stats.get("abnormalCount"));
            result.put("summary", summary);
        } catch (Exception e) {
            log.error("获取异动报表失败", e);
            result.put("summary", Collections.emptyMap());
            result.put("chartData", Collections.emptyList());
            result.put("distribution", Collections.emptyList());
            result.put("list", Collections.emptyList());
        }

        return Result.success(result);
    }

    // ============== Excel 工具方法 ==============

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        Font font = workbook.createFont();
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private void createCell(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private void writeExcel(HttpServletResponse response, Workbook workbook, String filePrefix) throws IOException {
        String filename = filePrefix + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
        workbook.write(response.getOutputStream());
    }

    private String str(Object value) {
        return value == null ? "" : value.toString();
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
