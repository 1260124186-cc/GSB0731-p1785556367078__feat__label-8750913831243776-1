package com.rubber.inventory.service;

import com.rubber.inventory.vo.BatchTransactionVO;
import com.rubber.inventory.vo.MaterialEntryVO;
import com.rubber.inventory.vo.ProductOutboundVO;
import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

/**
 * 导出服务接口
 */
public interface ExportService {

    void exportMaterialEntriesToExcel(List<MaterialEntryVO> entries, HttpServletResponse response);

    void exportMaterialEntriesToPdf(List<MaterialEntryVO> entries, HttpServletResponse response);

    void exportMaterialEntryToPdf(MaterialEntryVO entry, HttpServletResponse response);

    void exportProductOutboundsToExcel(List<ProductOutboundVO> outbounds, HttpServletResponse response);

    void exportProductOutboundsToPdf(List<ProductOutboundVO> outbounds, HttpServletResponse response);

    void exportProductOutboundToPdf(ProductOutboundVO outbound, HttpServletResponse response);

    void exportTransactionsToExcel(List<BatchTransactionVO> transactions, HttpServletResponse response);
}
