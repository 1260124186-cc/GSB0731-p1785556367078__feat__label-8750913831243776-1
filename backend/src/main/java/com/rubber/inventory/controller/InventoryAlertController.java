package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.AlertHandleDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.vo.AlertVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 库存预警Controller
 */
@RestController
@RequestMapping("/inventory-alerts")
@RequiredArgsConstructor
public class InventoryAlertController {

    private final InventoryAlertMapper inventoryAlertMapper;
    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final UserMapper userMapper;

    @GetMapping
    public Result<PageResult<AlertVO>> page(QueryDTO queryDTO,
                                            @RequestParam(required = false) String alertType,
                                            @RequestParam(required = false) String alertLevel,
                                            @RequestParam(required = false) String source,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(required = false) Integer isHandled) {
        Page<InventoryAlert> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryAlert> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(alertType)) {
            wrapper.eq(InventoryAlert::getAlertType, alertType);
        }
        if (StringUtils.hasText(alertLevel)) {
            wrapper.eq(InventoryAlert::getAlertLevel, alertLevel);
        }
        if (StringUtils.hasText(source)) {
            wrapper.eq(InventoryAlert::getSource, source);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(InventoryAlert::getStatus, status);
        } else if (StringUtils.hasText(queryDTO.getAlertStatus())) {
            wrapper.eq(InventoryAlert::getStatus, queryDTO.getAlertStatus());
        }
        if (isHandled != null) {
            wrapper.eq(InventoryAlert::getIsHandled, isHandled);
        }
        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(InventoryAlert::getItemType, queryDTO.getItemType());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(InventoryAlert::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(InventoryAlert::getAlertMessage, queryDTO.getKeyword())
                    .or().like(InventoryAlert::getBatchNo, queryDTO.getKeyword()));
        }

        wrapper.eq(InventoryAlert::getDeleted, 0)
                .orderByDesc(InventoryAlert::getAlertTime);

        Page<InventoryAlert> result = inventoryAlertMapper.selectPage(page, wrapper);
        List<AlertVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return Result.success(new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList));
    }

    /**
     * 预警级别/类型统计
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> statistics() {
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("unhandled", inventoryAlertMapper.countUnhandled());
        data.put("byLevel", inventoryAlertMapper.countUnhandledByLevel());
        data.put("byType", inventoryAlertMapper.countUnhandledByType());
        return Result.success(data);
    }

    /**
     * 处理预警（支持状态流转：RESOLVED/IGNORED/PROCESSING）
     */
    @PutMapping("/{id}/handle")
    @OperationLog(module = "库存管理", operation = "处理库存预警")
    public Result<Void> handle(@PathVariable Long id, @RequestBody AlertHandleDTO body,
                               @AuthenticationPrincipal SecurityUser user) {
        InventoryAlert alert = inventoryAlertMapper.selectById(id);
        if (alert == null) {
            return Result.fail("预警不存在");
        }
        String handleStatus = StringUtils.hasText(body.getStatus()) ? body.getStatus() : Constants.ALERT_STATUS_RESOLVED;
        alert.setStatus(handleStatus);
        boolean resolved = Constants.ALERT_STATUS_RESOLVED.equals(handleStatus)
                || Constants.ALERT_STATUS_IGNORED.equals(handleStatus);
        alert.setIsHandled(resolved ? 1 : 0);
        if (user != null) {
            alert.setHandlerId(user.getId());
            alert.setHandlerName(user.getRealName() != null ? user.getRealName() : user.getUsername());
        }
        alert.setHandleTime(LocalDateTime.now());
        alert.setHandleRemark(body.getHandleRemark());
        inventoryAlertMapper.updateById(alert);
        return Result.success();
    }

    private AlertVO convertToVO(InventoryAlert alert) {
        AlertVO vo = new AlertVO();
        BeanUtils.copyProperties(alert, vo);
        if (alert.getWarehouseId() != null) {
            Warehouse w = warehouseMapper.selectById(alert.getWarehouseId());
            if (w != null) vo.setWarehouseName(w.getWarehouseName());
        }
        if (Constants.ITEM_TYPE_MATERIAL.equals(alert.getItemType())) {
            Material m = materialMapper.selectById(alert.getItemId());
            if (m != null) {
                vo.setItemCode(m.getMaterialCode());
                vo.setItemName(m.getMaterialName());
            }
        } else if (Constants.ITEM_TYPE_PRODUCT.equals(alert.getItemType())) {
            Product p = productMapper.selectById(alert.getItemId());
            if (p != null) {
                vo.setItemCode(p.getProductCode());
                vo.setItemName(p.getProductName());
            }
        }
        if (alert.getHandlerId() != null && !StringUtils.hasText(alert.getHandlerName())) {
            User u = userMapper.selectById(alert.getHandlerId());
            if (u != null) vo.setHandlerName(u.getRealName() != null ? u.getRealName() : u.getUsername());
        }
        return vo;
    }
}
