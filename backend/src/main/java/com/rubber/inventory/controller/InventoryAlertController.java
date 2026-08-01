package com.rubber.inventory.controller;

import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.AlertHandleDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.InventoryAlertService;
import com.rubber.inventory.vo.InventoryAlertRecordVO;
import com.rubber.inventory.vo.InventoryAlertVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 库存预警控制器
 */
@RestController
@RequestMapping("/inventory-alerts")
@RequiredArgsConstructor
public class InventoryAlertController {

    private final InventoryAlertService inventoryAlertService;

    @GetMapping
    public Result<PageResult<InventoryAlertVO>> page(QueryDTO queryDTO,
                                                     @RequestParam(required = false) String alertType,
                                                     @RequestParam(required = false) String alertLevel,
                                                     @RequestParam(required = false) Integer isHandled,
                                                     @RequestParam(required = false) String handleStatus) {
        return Result.success(inventoryAlertService.page(queryDTO, alertType, alertLevel, isHandled, handleStatus));
    }

    @GetMapping("/{id}/records")
    public Result<List<InventoryAlertRecordVO>> records(@PathVariable Long id) {
        return Result.success(inventoryAlertService.listRecords(id));
    }

    @PutMapping("/{id}/handle")
    @OperationLog(module = "库存管理", operation = "处理库存预警")
    public Result<Void> handle(@PathVariable Long id, @RequestBody AlertHandleDTO dto,
                               @AuthenticationPrincipal SecurityUser user) {
        inventoryAlertService.handle(id, dto, user != null ? user.getId() : null);
        return Result.success();
    }
}
