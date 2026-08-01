package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.AlertHandleDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.InventoryAlert;
import com.rubber.inventory.entity.InventoryAlertHandle;
import com.rubber.inventory.entity.Material;
import com.rubber.inventory.entity.Product;
import com.rubber.inventory.entity.User;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/inventory-alerts")
@RequiredArgsConstructor
public class InventoryAlertController {

    private final InventoryAlertMapper inventoryAlertMapper;
    private final InventoryAlertHandleMapper alertHandleMapper;
    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final UserMapper userMapper;
    private final InventoryService inventoryService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(
            QueryDTO queryDTO,
            @RequestParam(required = false) String alertType,
            @RequestParam(required = false) String alertLevel,
            @RequestParam(required = false) String handleStatus,
            @RequestParam(required = false) Integer isHandled,
            @RequestParam(required = false) Long warehouseId) {

        Page<InventoryAlert> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryAlert> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(alertType)) {
            wrapper.eq(InventoryAlert::getAlertType, alertType);
        }
        if (StringUtils.hasText(alertLevel)) {
            wrapper.eq(InventoryAlert::getAlertLevel, alertLevel);
        }
        if (StringUtils.hasText(handleStatus)) {
            wrapper.eq(InventoryAlert::getHandleStatus, handleStatus);
        } else if (isHandled != null) {
            wrapper.eq(InventoryAlert::getIsHandled, isHandled);
        }
        if (warehouseId != null) {
            wrapper.eq(InventoryAlert::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(InventoryAlert::getItemType, queryDTO.getItemType());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(InventoryAlert::getAlertMessage, queryDTO.getKeyword());
        }

        wrapper.eq(InventoryAlert::getDeleted, 0)
                .orderByDesc(InventoryAlert::getAlertTime);

        Page<InventoryAlert> result = inventoryAlertMapper.selectPage(page, wrapper);

        List<Map<String, Object>> voList = result.getRecords().stream()
                .map(this::convertToMap)
                .collect(Collectors.toList());

        return Result.success(new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        InventoryAlert alert = inventoryAlertMapper.selectById(id);
        if (alert == null) {
            return Result.success(null);
        }
        Map<String, Object> map = convertToMap(alert);

        List<Map<String, Object>> handleRecords = alertHandleMapper.selectByAlertId(id);
        map.put("handleRecords", handleRecords);

        return Result.success(map);
    }

    @GetMapping("/{id}/handle-records")
    public Result<List<Map<String, Object>>> handleRecords(@PathVariable Long id) {
        return Result.success(alertHandleMapper.selectByAlertId(id));
    }

    @PutMapping("/{id}/handle")
    @OperationLog(module = "库存管理", operation = "处理库存预警")
    public Result<Void> handle(@PathVariable Long id,
                                @RequestBody AlertHandleDTO dto,
                                @AuthenticationPrincipal SecurityUser user) {
        InventoryAlert alert = inventoryAlertMapper.selectById(id);
        if (alert == null) {
            return Result.fail("预警记录不存在");
        }

        String handleStatus = StringUtils.hasText(dto.getHandleStatus())
                ? dto.getHandleStatus() : Constants.HANDLE_STATUS_RESOLVED;

        alert.setIsHandled(Constants.HANDLE_STATUS_RESOLVED.equals(handleStatus) ? 1 : 0);
        alert.setHandleStatus(handleStatus);
        alert.setHandlerId(user != null ? user.getId() : null);
        alert.setHandleTime(LocalDateTime.now());
        alert.setHandleRemark(dto.getHandleRemark());
        inventoryAlertMapper.updateById(alert);

        InventoryAlertHandle handleRecord = new InventoryAlertHandle();
        handleRecord.setAlertId(id);
        handleRecord.setHandleStatus(handleStatus);
        handleRecord.setHandleAction(StringUtils.hasText(dto.getHandleAction())
                ? dto.getHandleAction() : Constants.HANDLE_ACTION_CONFIRM);
        handleRecord.setHandlerId(user != null ? user.getId() : null);
        handleRecord.setHandlerName(user != null ? user.getRealName() : null);
        handleRecord.setHandleTime(LocalDateTime.now());
        handleRecord.setHandleRemark(dto.getHandleRemark());
        handleRecord.setBeforeQuantity(dto.getBeforeQuantity());
        handleRecord.setAfterQuantity(dto.getAfterQuantity());
        alertHandleMapper.insert(handleRecord);

        return Result.success();
    }

    @PostMapping("/check")
    @OperationLog(module = "库存管理", operation = "手动触发预警检查")
    public Result<Map<String, Object>> triggerCheck() {
        int beforeCount = inventoryAlertMapper.countUnhandled();
        inventoryService.checkInventoryAlerts();
        int afterCount = inventoryAlertMapper.countUnhandled();

        Map<String, Object> result = new HashMap<>();
        result.put("beforeCount", beforeCount);
        result.put("afterCount", afterCount);
        result.put("newAlerts", afterCount - beforeCount);
        return Result.success(result);
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        Map<String, Object> stats = new HashMap<>();

        Long totalUnhandled = inventoryAlertMapper.selectCount(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getIsHandled, 0)
                        .eq(InventoryAlert::getDeleted, 0));
        stats.put("totalUnhandled", totalUnhandled);

        Long criticalCount = inventoryAlertMapper.selectCount(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getIsHandled, 0)
                        .eq(InventoryAlert::getAlertLevel, Constants.ALERT_LEVEL_CRITICAL)
                        .eq(InventoryAlert::getDeleted, 0));
        stats.put("criticalCount", criticalCount);

        Long highCount = inventoryAlertMapper.selectCount(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getIsHandled, 0)
                        .eq(InventoryAlert::getAlertLevel, Constants.ALERT_LEVEL_HIGH)
                        .eq(InventoryAlert::getDeleted, 0));
        stats.put("highCount", highCount);

        Long lowStockCount = inventoryAlertMapper.selectCount(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getIsHandled, 0)
                        .eq(InventoryAlert::getAlertType, Constants.ALERT_TYPE_LOW_STOCK)
                        .eq(InventoryAlert::getDeleted, 0));
        stats.put("lowStockCount", lowStockCount);

        Long expiringCount = inventoryAlertMapper.selectCount(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getIsHandled, 0)
                        .eq(InventoryAlert::getAlertType, Constants.ALERT_TYPE_EXPIRING)
                        .eq(InventoryAlert::getDeleted, 0));
        stats.put("expiringCount", expiringCount);

        return Result.success(stats);
    }

    private Map<String, Object> convertToMap(InventoryAlert alert) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", alert.getId());
        map.put("inventoryId", alert.getInventoryId());
        map.put("itemType", alert.getItemType());
        map.put("itemId", alert.getItemId());
        map.put("warehouseId", alert.getWarehouseId());
        map.put("batchNo", alert.getBatchNo());
        map.put("alertType", alert.getAlertType());
        map.put("alertLevel", alert.getAlertLevel() != null ? alert.getAlertLevel() : Constants.ALERT_LEVEL_MEDIUM);
        map.put("thresholdValue", alert.getThresholdValue());
        map.put("currentValue", alert.getCurrentValue());
        map.put("triggerCondition", alert.getTriggerCondition());
        map.put("alertMessage", alert.getAlertMessage());
        map.put("alertSource", alert.getAlertSource() != null ? alert.getAlertSource() : Constants.ALERT_SOURCE_SCHEDULED);
        map.put("isHandled", alert.getIsHandled());
        map.put("handleStatus", alert.getHandleStatus() != null ? alert.getHandleStatus() :
                (alert.getIsHandled() == 1 ? Constants.HANDLE_STATUS_RESOLVED : Constants.HANDLE_STATUS_PENDING));
        map.put("alertTime", alert.getAlertTime());
        map.put("handlerId", alert.getHandlerId());
        map.put("handleTime", alert.getHandleTime());
        map.put("handleRemark", alert.getHandleRemark());

        String itemName = null;
        String itemCode = null;
        if (Constants.ITEM_TYPE_MATERIAL.equals(alert.getItemType())) {
            Material m = materialMapper.selectById(alert.getItemId());
            if (m != null) {
                itemName = m.getMaterialName();
                itemCode = m.getMaterialCode();
            }
        } else if (Constants.ITEM_TYPE_PRODUCT.equals(alert.getItemType())) {
            Product p = productMapper.selectById(alert.getItemId());
            if (p != null) {
                itemName = p.getProductName();
                itemCode = p.getProductCode();
            }
        }
        map.put("itemName", itemName);
        map.put("itemCode", itemCode);

        if (alert.getWarehouseId() != null) {
            var w = warehouseMapper.selectById(alert.getWarehouseId());
            map.put("warehouseName", w != null ? w.getWarehouseName() : null);
        }

        if (alert.getHandlerId() != null) {
            User u = userMapper.selectById(alert.getHandlerId());
            map.put("handlerName", u != null ? u.getRealName() : null);
        }

        return map;
    }
}
