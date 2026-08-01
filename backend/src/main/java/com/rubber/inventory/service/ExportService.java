package com.rubber.inventory.service;

import com.rubber.inventory.vo.InventoryMovementVO;
import com.rubber.inventory.vo.MaterialEntryVO;
import com.rubber.inventory.vo.ProductOutboundVO;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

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
     * 导出库存异动流水到Excel
     */
    void exportInventoryMovementsToExcel(List<InventoryMovementVO> movements, HttpServletResponse response);

    /**
     * 导出库存异动流水到PDF
     */
    void exportInventoryMovementsToPdf(List<InventoryMovementVO> movements, HttpServletResponse response);
}
