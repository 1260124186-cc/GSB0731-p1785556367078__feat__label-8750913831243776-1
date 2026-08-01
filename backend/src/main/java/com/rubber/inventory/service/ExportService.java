package com.rubber.inventory.service;

import com.rubber.inventory.vo.InventoryAlertVO;
import com.rubber.inventory.vo.InventoryTransactionVO;
import com.rubber.inventory.vo.MaterialEntryVO;
import com.rubber.inventory.vo.ProductOutboundVO;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;
import java.util.Map;

/**
 * 导出服务接口
 */
public interface ExportService {

    /**
     * 导出入库单到Excel
     */
    void exportMaterialEntriesToExcel(List<MaterialEntryVO> entries, HttpServletResponse response);

    /**
     * 导出入库单到PDF
     */
    void exportMaterialEntriesToPdf(List<MaterialEntryVO> entries, HttpServletResponse response);

    /**
     * 导出单个入库单到PDF
     */
    void exportMaterialEntryToPdf(MaterialEntryVO entry, HttpServletResponse response);

    /**
     * 导出出库单到Excel
     */
    void exportProductOutboundsToExcel(List<ProductOutboundVO> outbounds, HttpServletResponse response);

    /**
     * 导出出库单到PDF
     */
    void exportProductOutboundsToPdf(List<ProductOutboundVO> outbounds, HttpServletResponse response);

    /**
     * 导出单个出库单到PDF
     */
    void exportProductOutboundToPdf(ProductOutboundVO outbound, HttpServletResponse response);

    /**
     * 导出库存预警到Excel
     */
    void exportInventoryAlertsToExcel(List<InventoryAlertVO> alerts, HttpServletResponse response);

    /**
     * 导出库存异动到Excel
     */
    void exportInventoryTransactionsToExcel(List<InventoryTransactionVO> transactions, HttpServletResponse response);

    /**
     * 导出库存异动分析报表到Excel（按物料汇总，与报表页口径一致）
     */
    void exportStockMovementToExcel(List<Map<String, Object>> reportList, HttpServletResponse response);
}
