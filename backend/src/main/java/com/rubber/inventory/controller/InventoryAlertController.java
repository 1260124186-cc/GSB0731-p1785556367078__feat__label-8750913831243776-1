package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.ExportService;
import com.rubber.inventory.service.InventoryAlertService;
import com.rubber.inventory.vo.InventoryAlertRecordVO;
import com.rubber.inventory.vo.InventoryAlertVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 库存预警控制器
 */
@RestController
@RequestMapping("/inventory-alerts")
@RequiredArgsConstructor
public class InventoryAlertController {

    private final InventoryAlertService inventoryAlertService;
    private final ExportService exportService;

    /**
     * 分页查询库存预警
     */
    @GetMapping
    public Result<PageResult<InventoryAlertVO>> page(QueryDTO queryDTO,
                                                     @RequestParam(required = false) String alertType,
                                                     @RequestParam(required = false) Integer isHandled,
                                                     @RequestParam(required = false) String alertLevel,
                                                     @RequestParam(required = false) String alertSource) {
        return Result.success(inventoryAlertService.page(queryDTO, alertType, isHandled, alertLevel, alertSource));
    }

    /**
     * 处理预警（写入处理记录）
     */
    @PutMapping("/{id}/handle")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    @OperationLog(module = "库存管理", operation = "处理库存预警")
    public Result<Void> handle(@PathVariable Long id, @RequestBody Map<String, String> body,
                               @AuthenticationPrincipal SecurityUser user) {
        inventoryAlertService.handle(id, body.get("handleRemark"), user != null ? user.getId() : null);
        return Result.success();
    }

    /**
     * 查询预警处理记录
     */
    @GetMapping("/{id}/records")
    public Result<List<InventoryAlertRecordVO>> records(@PathVariable Long id) {
        return Result.success(inventoryAlertService.listRecords(id));
    }

    /**
     * 手动触发一次全量预警检测
     */
    @PostMapping("/check")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    @OperationLog(module = "库存管理", operation = "手动检测库存预警")
    public Result<Void> check() {
        inventoryAlertService.triggerCheck();
        return Result.success();
    }

    /**
     * 导出库存预警Excel
     */
    @GetMapping("/export/excel")
    @OperationLog(module = "库存管理", operation = "导出库存预警Excel")
    public void exportExcel(QueryDTO queryDTO,
                            @RequestParam(required = false) String alertType,
                            @RequestParam(required = false) Integer isHandled,
                            @RequestParam(required = false) String alertLevel,
                            @RequestParam(required = false) String alertSource,
                            HttpServletResponse response) {
        List<InventoryAlertVO> list = inventoryAlertService.listForExport(queryDTO, alertType, isHandled, alertLevel, alertSource);
        exportService.exportInventoryAlertsToExcel(list, response);
    }
}
