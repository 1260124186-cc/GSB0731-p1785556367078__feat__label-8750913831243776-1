package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.ProductOutboundDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.ProductOutboundService;
import com.rubber.inventory.vo.ProductOutboundVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 产品出库管理控制器
 */
@RestController
@RequestMapping("/product-outbounds")
@RequiredArgsConstructor
public class ProductOutboundController {

    private final ProductOutboundService productOutboundService;
    private final ExportService exportService;

    /**
     * 分页查询出库记录
     */
    @GetMapping
    public Result<PageResult<ProductOutboundVO>> page(QueryDTO queryDTO) {
        return Result.success(productOutboundService.page(queryDTO));
    }

    /**
     * 获取出库详情
     */
    @GetMapping("/{id}")
    public Result<ProductOutboundVO> getDetail(@PathVariable Long id) {
        return Result.success(productOutboundService.getDetail(id));
    }

    /**
     * 新增出库单
     */
    @PostMapping
    @OperationLog(module = "产品出库", operation = "新增出库单")
    public Result<Void> create(@Valid @RequestBody ProductOutboundDTO dto) {
        productOutboundService.create(dto);
        return Result.success();
    }

    /**
     * 修改出库单
     */
    @PutMapping("/{id}")
    @OperationLog(module = "产品出库", operation = "修改出库单")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ProductOutboundDTO dto) {
        dto.setId(id);
        productOutboundService.update(dto);
        return Result.success();
    }

    /**
     * 删除出库单
     */
    @DeleteMapping("/{id}")
    @OperationLog(module = "产品出库", operation = "删除出库单")
    public Result<Void> delete(@PathVariable Long id) {
        productOutboundService.delete(id);
        return Result.success();
    }

    /**
     * 导出出库记录到Excel
     */
    @GetMapping("/export/excel")
    @OperationLog(module = "产品出库", operation = "导出Excel")
    public void exportExcel(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        PageResult<ProductOutboundVO> result = productOutboundService.page(queryDTO);
        exportService.exportProductOutboundsToExcel(result.getRecords(), response);
    }

    /**
     * 导出出库记录到PDF
     */
    @GetMapping("/export/pdf")
    @OperationLog(module = "产品出库", operation = "导出PDF")
    public void exportPdf(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        PageResult<ProductOutboundVO> result = productOutboundService.page(queryDTO);
        exportService.exportProductOutboundsToPdf(result.getRecords(), response);
    }

    /**
     * 打印单个出库单(PDF)
     */
    @GetMapping("/{id}/print")
    @OperationLog(module = "产品出库", operation = "打印出库单")
    public void printOutbound(@PathVariable Long id, HttpServletResponse response) {
        ProductOutboundVO outbound = productOutboundService.getDetail(id);
        exportService.exportProductOutboundToPdf(outbound, response);
    }
}
