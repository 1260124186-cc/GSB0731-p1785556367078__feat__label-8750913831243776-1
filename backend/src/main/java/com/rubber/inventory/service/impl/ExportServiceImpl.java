package com.rubber.inventory.service.impl;

import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.vo.InventoryMovementVO;
import com.rubber.inventory.vo.MaterialEntryVO;
import com.rubber.inventory.vo.ProductOutboundVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 导出服务实现
 */
@Slf4j
@Service
public class ExportServiceImpl implements ExportService {

    private static final DeviceRgb HEADER_BG_COLOR = new DeviceRgb(64, 158, 255);
    private static final DeviceRgb TITLE_COLOR = new DeviceRgb(48, 49, 51);

    @Override
    public void exportMaterialEntriesToExcel(List<MaterialEntryVO> entries, HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("入库记录");

            // 表头样式
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle moneyStyle = createMoneyStyle(workbook);

            // 表头
            String[] headers = {"入库单号", "原料名称", "批次号", "数量", "单位", "单价(元)", "总金额(元)", 
                    "供应商", "来源地", "仓库", "库位", "入库日期", "检验结果", "检验员", "备注"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 4000);
            }

            // 数据行
            int rowNum = 1;
            for (MaterialEntryVO entry : entries) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, entry.getEntryNo(), dataStyle);
                createCell(row, 1, entry.getMaterialName(), dataStyle);
                createCell(row, 2, entry.getBatchNo(), dataStyle);
                createCell(row, 3, formatDecimal(entry.getQuantity()), dataStyle);
                createCell(row, 4, entry.getUnit(), dataStyle);
                createCell(row, 5, formatDecimal(entry.getUnitPrice()), moneyStyle);
                createCell(row, 6, formatDecimal(entry.getTotalAmount()), moneyStyle);
                createCell(row, 7, entry.getSupplierName(), dataStyle);
                createCell(row, 8, entry.getOriginLocation(), dataStyle);
                createCell(row, 9, entry.getWarehouseName(), dataStyle);
                createCell(row, 10, entry.getStorageLocation(), dataStyle);
                createCell(row, 11, formatDate(entry.getEntryDate()), dataStyle);
                createCell(row, 12, entry.getInspectionResult(), dataStyle);
                createCell(row, 13, entry.getInspector(), dataStyle);
                createCell(row, 14, entry.getRemark(), dataStyle);
            }

            // 输出
            String filename = "入库记录_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
            setExcelResponse(response, filename);
            workbook.write(response.getOutputStream());
        } catch (IOException e) {
            log.error("导出Excel失败", e);
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    @Override
    public void exportMaterialEntriesToPdf(List<MaterialEntryVO> entries, HttpServletResponse response) {
        try {
            String filename = "入库记录_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".pdf";
            setPdfResponse(response, filename);

            PdfWriter writer = new PdfWriter(response.getOutputStream());
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            PdfFont font = createChineseFont();
            
            // 标题
            Paragraph title = new Paragraph("原料入库记录")
                    .setFont(font)
                    .setFontSize(18)
                    .setFontColor(TITLE_COLOR)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20);
            document.add(title);

            // 表格
            float[] columnWidths = {80, 80, 70, 50, 40, 60, 80, 80, 70, 60};
            Table table = new Table(UnitValue.createPointArray(columnWidths));
            table.setWidth(UnitValue.createPercentValue(100));

            // 表头
            String[] headers = {"入库单号", "原料名称", "批次号", "数量", "单位", "单价", "总金额", "供应商", "入库日期", "检验结果"};
            for (String header : headers) {
                Cell cell = new Cell()
                        .add(new Paragraph(header).setFont(font).setFontSize(9))
                        .setBackgroundColor(HEADER_BG_COLOR)
                        .setFontColor(ColorConstants.WHITE)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(5);
                table.addHeaderCell(cell);
            }

            // 数据行
            for (MaterialEntryVO entry : entries) {
                addPdfCell(table, entry.getEntryNo(), font);
                addPdfCell(table, entry.getMaterialName(), font);
                addPdfCell(table, entry.getBatchNo(), font);
                addPdfCell(table, formatDecimal(entry.getQuantity()), font);
                addPdfCell(table, entry.getUnit(), font);
                addPdfCell(table, formatDecimal(entry.getUnitPrice()), font);
                addPdfCell(table, formatDecimal(entry.getTotalAmount()), font);
                addPdfCell(table, entry.getSupplierName(), font);
                addPdfCell(table, formatDate(entry.getEntryDate()), font);
                addPdfCell(table, entry.getInspectionResult(), font);
            }

            document.add(table);
            document.close();
        } catch (IOException e) {
            log.error("导出PDF失败", e);
            throw new RuntimeException("导出PDF失败", e);
        }
    }

    @Override
    public void exportMaterialEntryToPdf(MaterialEntryVO entry, HttpServletResponse response) {
        try {
            String filename = "入库单_" + entry.getEntryNo() + ".pdf";
            setPdfResponse(response, filename);

            PdfWriter writer = new PdfWriter(response.getOutputStream());
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            PdfFont font = createChineseFont();

            // 标题
            document.add(new Paragraph("原料入库单")
                    .setFont(font).setFontSize(20).setTextAlignment(TextAlignment.CENTER).setMarginBottom(20));

            document.add(new Paragraph("入库单号: " + entry.getEntryNo())
                    .setFont(font).setFontSize(12).setTextAlignment(TextAlignment.RIGHT).setMarginBottom(10));

            // 详情表格
            Table table = new Table(UnitValue.createPercentArray(new float[]{30, 70}));
            table.setWidth(UnitValue.createPercentValue(100));

            addDetailRow(table, "原料名称", entry.getMaterialName(), font);
            addDetailRow(table, "批次号", entry.getBatchNo(), font);
            addDetailRow(table, "数量", formatDecimal(entry.getQuantity()) + " " + entry.getUnit(), font);
            addDetailRow(table, "单价", formatDecimal(entry.getUnitPrice()) + " 元", font);
            addDetailRow(table, "总金额", formatDecimal(entry.getTotalAmount()) + " 元", font);
            addDetailRow(table, "供应商", entry.getSupplierName(), font);
            addDetailRow(table, "来源地", entry.getOriginLocation(), font);
            addDetailRow(table, "入库仓库", entry.getWarehouseName(), font);
            addDetailRow(table, "库位", entry.getStorageLocation(), font);
            addDetailRow(table, "入库日期", formatDate(entry.getEntryDate()), font);
            addDetailRow(table, "检验报告编号", entry.getInspectionNo(), font);
            addDetailRow(table, "检验结果", entry.getInspectionResult(), font);
            addDetailRow(table, "检验员", entry.getInspector(), font);
            addDetailRow(table, "备注", entry.getRemark(), font);

            document.add(table);
            document.close();
        } catch (IOException e) {
            log.error("导出PDF失败", e);
            throw new RuntimeException("导出PDF失败", e);
        }
    }

    @Override
    public void exportProductOutboundsToExcel(List<ProductOutboundVO> outbounds, HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("出库记录");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle moneyStyle = createMoneyStyle(workbook);

            String[] headers = {"出库单号", "产品名称", "批次号", "数量", "单位", "单价(元)", "总金额(元)",
                    "客户", "发出地", "仓库", "库位", "出库日期", "承运商", "运单号", "备注"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 4000);
            }

            int rowNum = 1;
            for (ProductOutboundVO outbound : outbounds) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, outbound.getOutboundNo(), dataStyle);
                createCell(row, 1, outbound.getProductName(), dataStyle);
                createCell(row, 2, outbound.getBatchNo(), dataStyle);
                createCell(row, 3, formatDecimal(outbound.getQuantity()), dataStyle);
                createCell(row, 4, outbound.getUnit(), dataStyle);
                createCell(row, 5, formatDecimal(outbound.getUnitPrice()), moneyStyle);
                createCell(row, 6, formatDecimal(outbound.getTotalAmount()), moneyStyle);
                createCell(row, 7, outbound.getCustomerName(), dataStyle);
                createCell(row, 8, outbound.getDestination(), dataStyle);
                createCell(row, 9, outbound.getWarehouseName(), dataStyle);
                createCell(row, 10, outbound.getStorageLocation(), dataStyle);
                createCell(row, 11, formatDate(outbound.getOutboundDate()), dataStyle);
                createCell(row, 12, outbound.getTransporter(), dataStyle);
                createCell(row, 13, outbound.getTrackingNo(), dataStyle);
                createCell(row, 14, outbound.getRemark(), dataStyle);
            }

            String filename = "出库记录_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
            setExcelResponse(response, filename);
            workbook.write(response.getOutputStream());
        } catch (IOException e) {
            log.error("导出Excel失败", e);
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    @Override
    public void exportProductOutboundsToPdf(List<ProductOutboundVO> outbounds, HttpServletResponse response) {
        try {
            String filename = "出库记录_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".pdf";
            setPdfResponse(response, filename);

            PdfWriter writer = new PdfWriter(response.getOutputStream());
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            PdfFont font = createChineseFont();

            document.add(new Paragraph("产品出库记录")
                    .setFont(font).setFontSize(18).setTextAlignment(TextAlignment.CENTER).setMarginBottom(20));

            float[] columnWidths = {80, 80, 70, 50, 40, 60, 80, 80, 70, 60};
            Table table = new Table(UnitValue.createPointArray(columnWidths));
            table.setWidth(UnitValue.createPercentValue(100));

            String[] headers = {"出库单号", "产品名称", "批次号", "数量", "单位", "单价", "总金额", "客户", "出库日期", "承运商"};
            for (String header : headers) {
                Cell cell = new Cell()
                        .add(new Paragraph(header).setFont(font).setFontSize(9))
                        .setBackgroundColor(HEADER_BG_COLOR)
                        .setFontColor(ColorConstants.WHITE)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(5);
                table.addHeaderCell(cell);
            }

            for (ProductOutboundVO outbound : outbounds) {
                addPdfCell(table, outbound.getOutboundNo(), font);
                addPdfCell(table, outbound.getProductName(), font);
                addPdfCell(table, outbound.getBatchNo(), font);
                addPdfCell(table, formatDecimal(outbound.getQuantity()), font);
                addPdfCell(table, outbound.getUnit(), font);
                addPdfCell(table, formatDecimal(outbound.getUnitPrice()), font);
                addPdfCell(table, formatDecimal(outbound.getTotalAmount()), font);
                addPdfCell(table, outbound.getCustomerName(), font);
                addPdfCell(table, formatDate(outbound.getOutboundDate()), font);
                addPdfCell(table, outbound.getTransporter(), font);
            }

            document.add(table);
            document.close();
        } catch (IOException e) {
            log.error("导出PDF失败", e);
            throw new RuntimeException("导出PDF失败", e);
        }
    }

    @Override
    public void exportProductOutboundToPdf(ProductOutboundVO outbound, HttpServletResponse response) {
        try {
            String filename = "出库单_" + outbound.getOutboundNo() + ".pdf";
            setPdfResponse(response, filename);

            PdfWriter writer = new PdfWriter(response.getOutputStream());
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            PdfFont font = createChineseFont();

            document.add(new Paragraph("产品出库单")
                    .setFont(font).setFontSize(20).setTextAlignment(TextAlignment.CENTER).setMarginBottom(20));

            document.add(new Paragraph("出库单号: " + outbound.getOutboundNo())
                    .setFont(font).setFontSize(12).setTextAlignment(TextAlignment.RIGHT).setMarginBottom(10));

            Table table = new Table(UnitValue.createPercentArray(new float[]{30, 70}));
            table.setWidth(UnitValue.createPercentValue(100));

            addDetailRow(table, "产品名称", outbound.getProductName(), font);
            addDetailRow(table, "批次号", outbound.getBatchNo(), font);
            addDetailRow(table, "数量", formatDecimal(outbound.getQuantity()) + " " + outbound.getUnit(), font);
            addDetailRow(table, "单价", formatDecimal(outbound.getUnitPrice()) + " 元", font);
            addDetailRow(table, "总金额", formatDecimal(outbound.getTotalAmount()) + " 元", font);
            addDetailRow(table, "客户", outbound.getCustomerName(), font);
            addDetailRow(table, "发出地", outbound.getDestination(), font);
            addDetailRow(table, "出库仓库", outbound.getWarehouseName(), font);
            addDetailRow(table, "库位", outbound.getStorageLocation(), font);
            addDetailRow(table, "出库日期", formatDate(outbound.getOutboundDate()), font);
            addDetailRow(table, "运输方式", outbound.getTransportMethod(), font);
            addDetailRow(table, "承运商", outbound.getTransporter(), font);
            addDetailRow(table, "运单号", outbound.getTrackingNo(), font);
            addDetailRow(table, "备注", outbound.getRemark(), font);

            document.add(table);
            document.close();
        } catch (IOException e) {
            log.error("导出PDF失败", e);
            throw new RuntimeException("导出PDF失败", e);
        }
    }

    // ============== 库存异动导出 ==============

    @Override
    public void exportMovementsToExcel(List<InventoryMovementVO> movements, HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("库存异动");

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle moneyStyle = createMoneyStyle(workbook);

            String[] headers = {"异动单号", "物料类型", "物料编号", "物料名称", "规格", "批次号", "仓库", "库位",
                    "业务类型", "异动性质", "方向", "数量", "变动前", "变动后", "单价(元)", "金额(元)",
                    "关联单据", "操作人", "异动时间", "备注"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 4200);
            }

            int rowNum = 1;
            for (InventoryMovementVO m : movements) {
                Row row = sheet.createRow(rowNum++);
                createCell(row, 0, m.getMovementNo(), dataStyle);
                createCell(row, 1, "MATERIAL".equals(m.getItemType()) ? "原料" : "产品", dataStyle);
                createCell(row, 2, m.getItemCode(), dataStyle);
                createCell(row, 3, m.getItemName(), dataStyle);
                createCell(row, 4, m.getSpecification(), dataStyle);
                createCell(row, 5, m.getBatchNo(), dataStyle);
                createCell(row, 6, m.getWarehouseName(), dataStyle);
                createCell(row, 7, m.getStorageLocation(), dataStyle);
                createCell(row, 8, bizTypeName(m.getBizType()), dataStyle);
                createCell(row, 9, changeTypeName(m.getChangeType()), dataStyle);
                createCell(row, 10, "IN".equals(m.getDirection()) ? "入库" : "出库", dataStyle);
                createCell(row, 11, formatDecimal(m.getQuantity()), dataStyle);
                createCell(row, 12, formatDecimal(m.getBeforeQuantity()), dataStyle);
                createCell(row, 13, formatDecimal(m.getAfterQuantity()), dataStyle);
                createCell(row, 14, formatDecimal(m.getUnitPrice()), moneyStyle);
                createCell(row, 15, formatDecimal(m.getTotalAmount()), moneyStyle);
                createCell(row, 16, m.getRelatedBillNo(), dataStyle);
                createCell(row, 17, m.getOperatorName(), dataStyle);
                createCell(row, 18, m.getOccurrenceTime() != null
                        ? m.getOccurrenceTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "", dataStyle);
                createCell(row, 19, m.getRemark(), dataStyle);
            }

            String filename = "库存异动_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx";
            setExcelResponse(response, filename);
            workbook.write(response.getOutputStream());
        } catch (IOException e) {
            log.error("导出异动Excel失败", e);
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    private String bizTypeName(String bizType) {
        if (bizType == null) return "";
        switch (bizType) {
            case "INBOUND": return "入库";
            case "OUTBOUND": return "出库";
            case "ADJUST": return "库存调整";
            case "CHECK": return "盘点差异";
            default: return bizType;
        }
    }

    private String changeTypeName(String changeType) {
        if (changeType == null) return "";
        switch (changeType) {
            case "NORMAL": return "正常";
            case "MANUAL": return "人工调整";
            case "ABNORMAL": return "异常波动";
            case "DUPLICATE": return "重复操作";
            default: return changeType;
        }
    }

    // ============== 工具方法 ==============

    private PdfFont createChineseFont() throws IOException {
        return PdfFontFactory.createFont("STSong-Light", PdfEncodings.IDENTITY_H);
    }

    private void addPdfCell(Table table, String text, PdfFont font) {
        Cell cell = new Cell()
                .add(new Paragraph(text != null ? text : "").setFont(font).setFontSize(8))
                .setTextAlignment(TextAlignment.CENTER)
                .setPadding(4);
        table.addCell(cell);
    }

    private void addDetailRow(Table table, String label, String value, PdfFont font) {
        Cell labelCell = new Cell()
                .add(new Paragraph(label).setFont(font).setFontSize(10))
                .setBackgroundColor(new DeviceRgb(245, 247, 250))
                .setPadding(8);
        Cell valueCell = new Cell()
                .add(new Paragraph(value != null ? value : "-").setFont(font).setFontSize(10))
                .setPadding(8);
        table.addCell(labelCell);
        table.addCell(valueCell);
    }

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

    private CellStyle createMoneyStyle(Workbook workbook) {
        CellStyle style = createDataStyle(workbook);
        style.setAlignment(HorizontalAlignment.RIGHT);
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("#,##0.00"));
        return style;
    }

    private void createCell(Row row, int col, String value, CellStyle style) {
        org.apache.poi.ss.usermodel.Cell cell = row.createCell(col);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private String formatDecimal(BigDecimal value) {
        return value != null ? value.toPlainString() : "";
    }

    private String formatDate(LocalDate date) {
        return date != null ? date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "";
    }

    private void setExcelResponse(HttpServletResponse response, String filename) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
    }

    private void setPdfResponse(HttpServletResponse response, String filename) throws IOException {
        response.setContentType("application/pdf");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
    }
}
