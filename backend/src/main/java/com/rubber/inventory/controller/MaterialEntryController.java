package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.MaterialEntryDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.MaterialEntryService;
import com.rubber.inventory.vo.MaterialEntryVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 原料入库管理控制器
 */
@RestController
@RequestMapping("/material-entries")
@RequiredArgsConstructor
public class MaterialEntryController {

    private final MaterialEntryService materialEntryService;
    private final ExportService exportService;

    /**
     * 分页查询入库记录
     */
    @GetMapping
    public Result<PageResult<MaterialEntryVO>> page(QueryDTO queryDTO) {
        return Result.success(materialEntryService.page(queryDTO));
    }

    /**
     * 获取入库详情
     */
    @GetMapping("/{id}")
    public Result<MaterialEntryVO> getDetail(@PathVariable Long id) {
        return Result.success(materialEntryService.getDetail(id));
    }

    /**
     * 新增入库单
     */
    @PostMapping
    @OperationLog(module = "原料入库", operation = "新增入库单")
    public Result<Void> create(@Valid @RequestBody MaterialEntryDTO dto) {
        materialEntryService.create(dto);
        return Result.success();
    }

    /**
     * 修改入库单
     */
    @PutMapping("/{id}")
    @OperationLog(module = "原料入库", operation = "修改入库单")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody MaterialEntryDTO dto) {
        dto.setId(id);
        materialEntryService.update(dto);
        return Result.success();
    }

    /**
     * 删除入库单
     */
    @DeleteMapping("/{id}")
    @OperationLog(module = "原料入库", operation = "删除入库单")
    public Result<Void> delete(@PathVariable Long id) {
        materialEntryService.delete(id);
        return Result.success();
    }

    /**
     * 导出入库记录到Excel
     */
    @GetMapping("/export/excel")
    @OperationLog(module = "原料入库", operation = "导出Excel")
    public void exportExcel(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000); // 导出最多10000条
        PageResult<MaterialEntryVO> result = materialEntryService.page(queryDTO);
        exportService.exportMaterialEntriesToExcel(result.getRecords(), response);
    }

    /**
     * 导出入库记录到PDF
     */
    @GetMapping("/export/pdf")
    @OperationLog(module = "原料入库", operation = "导出PDF")
    public void exportPdf(QueryDTO queryDTO, HttpServletResponse response) {
        queryDTO.setCurrent(1);
        queryDTO.setSize(10000);
        PageResult<MaterialEntryVO> result = materialEntryService.page(queryDTO);
        exportService.exportMaterialEntriesToPdf(result.getRecords(), response);
    }

    /**
     * 打印单个入库单(PDF)
     */
    @GetMapping("/{id}/print")
    @OperationLog(module = "原料入库", operation = "打印入库单")
    public void printEntry(@PathVariable Long id, HttpServletResponse response) {
        MaterialEntryVO entry = materialEntryService.getDetail(id);
        exportService.exportMaterialEntryToPdf(entry, response);
    }
}
