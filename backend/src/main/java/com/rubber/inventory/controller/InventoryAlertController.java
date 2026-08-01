package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.InventoryAlert;
import com.rubber.inventory.mapper.InventoryAlertMapper;
import com.rubber.inventory.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/inventory-alerts")
@RequiredArgsConstructor
public class InventoryAlertController {

    private final InventoryAlertMapper inventoryAlertMapper;

    @GetMapping
    public Result<PageResult<InventoryAlert>> page(QueryDTO queryDTO,
                                                    @RequestParam(required = false) String alertType,
                                                    @RequestParam(required = false) Integer isHandled) {
        Page<InventoryAlert> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryAlert> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(alertType)) {
            wrapper.eq(InventoryAlert::getAlertType, alertType);
        }
        if (isHandled != null) {
            wrapper.eq(InventoryAlert::getIsHandled, isHandled);
        }
        wrapper.eq(InventoryAlert::getDeleted, 0).orderByDesc(InventoryAlert::getAlertTime);
        return Result.success(PageResult.of(inventoryAlertMapper.selectPage(page, wrapper)));
    }

    @PutMapping("/{id}/handle")
    @OperationLog(module = "库存管理", operation = "处理库存预警")
    public Result<Void> handle(@PathVariable Long id, @RequestBody Map<String, String> body,
                               @AuthenticationPrincipal SecurityUser user) {
        InventoryAlert alert = inventoryAlertMapper.selectById(id);
        if (alert != null) {
            alert.setIsHandled(1);
            alert.setHandlerId(user != null ? user.getId() : null);
            alert.setHandleTime(LocalDateTime.now());
            alert.setHandleRemark(body.get("handleRemark"));
            inventoryAlertMapper.updateById(alert);
        }
        return Result.success();
    }
}
