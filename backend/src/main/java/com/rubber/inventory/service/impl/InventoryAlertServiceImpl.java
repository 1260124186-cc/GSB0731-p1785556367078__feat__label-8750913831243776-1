package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.AlertHandleDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.InventoryAlertService;
import com.rubber.inventory.vo.InventoryAlertRecordVO;
import com.rubber.inventory.vo.InventoryAlertVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 库存预警Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryAlertServiceImpl extends ServiceImpl<InventoryAlertMapper, InventoryAlert>
        implements InventoryAlertService {

    private final InventoryAlertRecordMapper alertRecordMapper;
    private final InventoryMapper inventoryMapper;
    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<InventoryAlertVO> page(QueryDTO queryDTO, String alertType, String alertLevel,
                                             Integer isHandled, String handleStatus) {
        Page<InventoryAlert> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<InventoryAlert> result = this.page(page, buildWrapper(queryDTO, alertType, alertLevel, isHandled, handleStatus));
        List<InventoryAlertVO> voList = result.getRecords().stream()
                .map(this::convertToVO).collect(Collectors.toList());
        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public List<InventoryAlertVO> list(QueryDTO queryDTO, String alertType, String alertLevel,
                                       Integer isHandled, String handleStatus) {
        return this.list(buildWrapper(queryDTO, alertType, alertLevel, isHandled, handleStatus)).stream()
                .map(this::convertToVO).collect(Collectors.toList());
    }

    private LambdaQueryWrapper<InventoryAlert> buildWrapper(QueryDTO q, String alertType, String alertLevel,
                                                            Integer isHandled, String handleStatus) {
        LambdaQueryWrapper<InventoryAlert> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(alertType)) {
            wrapper.eq(InventoryAlert::getAlertType, alertType);
        }
        if (StringUtils.hasText(alertLevel)) {
            wrapper.eq(InventoryAlert::getAlertLevel, alertLevel);
        }
        if (isHandled != null) {
            wrapper.eq(InventoryAlert::getIsHandled, isHandled);
        }
        if (StringUtils.hasText(handleStatus)) {
            wrapper.eq(InventoryAlert::getHandleStatus, handleStatus);
        }
        if (q.getWarehouseId() != null) {
            wrapper.eq(InventoryAlert::getWarehouseId, q.getWarehouseId());
        }
        if (StringUtils.hasText(q.getItemType())) {
            wrapper.eq(InventoryAlert::getItemType, q.getItemType());
        }
        if (StringUtils.hasText(q.getKeyword())) {
            wrapper.and(w -> w.like(InventoryAlert::getBatchNo, q.getKeyword())
                    .or().like(InventoryAlert::getAlertMessage, q.getKeyword()));
        }
        if (q.getStartDate() != null) {
            wrapper.ge(InventoryAlert::getAlertTime, q.getStartDate().atStartOfDay());
        }
        if (q.getEndDate() != null) {
            wrapper.le(InventoryAlert::getAlertTime, q.getEndDate().atTime(23, 59, 59));
        }
        wrapper.eq(InventoryAlert::getDeleted, 0).orderByDesc(InventoryAlert::getAlertTime);
        return wrapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, AlertHandleDTO dto, Long userId) {
        InventoryAlert alert = this.getById(id);
        if (alert == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "预警记录不存在");
        }
        String fromStatus = StringUtils.hasText(alert.getHandleStatus())
                ? alert.getHandleStatus() : Constants.HANDLE_STATUS_PENDING;
        String toStatus = StringUtils.hasText(dto.getHandleStatus())
                ? dto.getHandleStatus() : Constants.HANDLE_STATUS_RESOLVED;

        alert.setHandleStatus(toStatus);
        alert.setHandlerId(userId);
        alert.setHandleTime(LocalDateTime.now());
        alert.setHandleRemark(dto.getHandleRemark());
        // 同步 is_handled 兼容旧逻辑：RESOLVED/IGNORED 视为已处理
        alert.setIsHandled(isFinished(toStatus) ? 1 : 0);
        this.updateById(alert);

        // 写处理记录
        InventoryAlertRecord record = new InventoryAlertRecord();
        record.setAlertId(id);
        record.setAction(resolveAction(fromStatus, toStatus));
        record.setFromStatus(fromStatus);
        record.setToStatus(toStatus);
        record.setHandlerId(userId);
        record.setHandleRemark(dto.getHandleRemark());
        record.setHandleTime(LocalDateTime.now());
        alertRecordMapper.insert(record);

        log.info("处理库存预警: id={}, {} -> {}", id, fromStatus, toStatus);
    }

    private boolean isFinished(String status) {
        return Constants.HANDLE_STATUS_RESOLVED.equals(status) || Constants.HANDLE_STATUS_IGNORED.equals(status);
    }

    private String resolveAction(String from, String to) {
        if (Constants.HANDLE_STATUS_PROCESSING.equals(to)) {
            return "PROCESSING";
        }
        if (Constants.HANDLE_STATUS_RESOLVED.equals(to)) {
            return "RESOLVED";
        }
        if (Constants.HANDLE_STATUS_IGNORED.equals(to)) {
            return "IGNORED";
        }
        if (Constants.HANDLE_STATUS_PENDING.equals(to) && isFinished(from)) {
            return "REOPEN";
        }
        return to;
    }

    @Override
    public List<InventoryAlertRecordVO> listRecords(Long alertId) {
        List<InventoryAlertRecord> records = alertRecordMapper.selectList(
                new LambdaQueryWrapper<InventoryAlertRecord>()
                        .eq(InventoryAlertRecord::getAlertId, alertId)
                        .eq(InventoryAlertRecord::getDeleted, 0)
                        .orderByAsc(InventoryAlertRecord::getHandleTime));
        return records.stream().map(r -> {
            InventoryAlertRecordVO vo = new InventoryAlertRecordVO();
            BeanUtils.copyProperties(r, vo);
            if (r.getHandlerId() != null) {
                User user = userMapper.selectById(r.getHandlerId());
                if (user != null) {
                    vo.setHandlerName(user.getRealName());
                }
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createAlert(Long inventoryId, String itemType, Long itemId, Long warehouseId, String batchNo,
                            String alertType, String alertSource, String alertLevel, String triggerCondition,
                            BigDecimal currentStock, BigDecimal threshold, String message) {
        // 去重：按 物料 + 仓库 + 批次 + 预警类型 统一判定，存在未处理（PENDING/PROCESSING）则不重复创建
        LambdaQueryWrapper<InventoryAlert> dupWrapper = new LambdaQueryWrapper<InventoryAlert>()
                .eq(InventoryAlert::getItemType, itemType)
                .eq(InventoryAlert::getItemId, itemId)
                .eq(InventoryAlert::getAlertType, alertType)
                .eq(InventoryAlert::getIsHandled, 0)
                .eq(InventoryAlert::getDeleted, 0);
        if (warehouseId != null) {
            dupWrapper.eq(InventoryAlert::getWarehouseId, warehouseId);
        } else {
            dupWrapper.isNull(InventoryAlert::getWarehouseId);
        }
        if (StringUtils.hasText(batchNo)) {
            dupWrapper.eq(InventoryAlert::getBatchNo, batchNo);
        } else {
            dupWrapper.isNull(InventoryAlert::getBatchNo);
        }
        if (this.count(dupWrapper) > 0) {
            return;
        }
        InventoryAlert alert = new InventoryAlert();
        alert.setInventoryId(inventoryId);
        alert.setItemType(itemType);
        alert.setItemId(itemId);
        alert.setWarehouseId(warehouseId);
        alert.setBatchNo(batchNo);
        alert.setAlertType(alertType);
        alert.setAlertSource(alertSource);
        alert.setAlertLevel(alertLevel);
        alert.setTriggerCondition(triggerCondition);
        alert.setCurrentStock(currentStock);
        alert.setThreshold(threshold);
        alert.setAlertMessage(message);
        alert.setIsHandled(0);
        alert.setHandleStatus(Constants.HANDLE_STATUS_PENDING);
        alert.setAlertTime(LocalDateTime.now());
        this.save(alert);
        log.warn("创建库存预警[{}]: {}", alertSource, message);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void realtimeCheck(String itemType, Long itemId, Long warehouseId) {
        if (warehouseId == null) {
            return;
        }
        // 按仓库判定：使用该仓库内该物料的库存合计
        BigDecimal warehouseStock = inventoryMapper.selectTotalQuantityByWarehouse(itemType, itemId, warehouseId);
        if (warehouseStock == null) {
            warehouseStock = BigDecimal.ZERO;
        }
        Warehouse warehouse = warehouseMapper.selectById(warehouseId);
        String whName = warehouse != null ? warehouse.getWarehouseName() : ("仓库#" + warehouseId);
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            if (material == null || material.getMinStock() == null) {
                return;
            }
            BigDecimal minStock = material.getMinStock();
            if (warehouseStock.compareTo(minStock) < 0) {
                createAlert(null, itemType, itemId, warehouseId, null,
                        Constants.ALERT_TYPE_LOW_STOCK, Constants.ALERT_SOURCE_REALTIME, Constants.ALERT_LEVEL_CRITICAL,
                        "仓库[" + whName + "]内库存 < 最低警戒线", warehouseStock, minStock,
                        "原料[" + material.getMaterialName() + "]在仓库[" + whName + "]库存不足，当前: " + warehouseStock + "，警戒线: " + minStock);
            } else if (warehouseStock.compareTo(minStock.multiply(Constants.NEAR_THRESHOLD_RATIO)) <= 0) {
                // 高于警戒线但接近（<= 警戒线 * 系数）
                createAlert(null, itemType, itemId, warehouseId, null,
                        Constants.ALERT_TYPE_NEAR_THRESHOLD, Constants.ALERT_SOURCE_REALTIME, Constants.ALERT_LEVEL_INFO,
                        "仓库[" + whName + "]内库存接近最低警戒线", warehouseStock, minStock,
                        "原料[" + material.getMaterialName() + "]在仓库[" + whName + "]库存接近警戒线，当前: " + warehouseStock + "，警戒线: " + minStock);
            }
        } else {
            Product product = productMapper.selectById(itemId);
            if (product == null || product.getMaxStock() == null) {
                return;
            }
            BigDecimal maxStock = product.getMaxStock();
            if (warehouseStock.compareTo(maxStock) > 0) {
                createAlert(null, itemType, itemId, warehouseId, null,
                        Constants.ALERT_TYPE_OVER_STOCK, Constants.ALERT_SOURCE_REALTIME, Constants.ALERT_LEVEL_WARNING,
                        "仓库[" + whName + "]内库存 > 最高限额", warehouseStock, maxStock,
                        "产品[" + product.getProductName() + "]在仓库[" + whName + "]库存超限，当前: " + warehouseStock + "，上限: " + maxStock);
            } else if (warehouseStock.compareTo(maxStock.multiply(Constants.NEAR_THRESHOLD_UPPER_RATIO)) >= 0) {
                // 低于上限但接近（>= 上限 * 系数）
                createAlert(null, itemType, itemId, warehouseId, null,
                        Constants.ALERT_TYPE_NEAR_THRESHOLD, Constants.ALERT_SOURCE_REALTIME, Constants.ALERT_LEVEL_INFO,
                        "仓库[" + whName + "]内库存接近最高限额", warehouseStock, maxStock,
                        "产品[" + product.getProductName() + "]在仓库[" + whName + "]库存接近上限，当前: " + warehouseStock + "，上限: " + maxStock);
            }
        }
    }

    private InventoryAlertVO convertToVO(InventoryAlert alert) {
        InventoryAlertVO vo = new InventoryAlertVO();
        BeanUtils.copyProperties(alert, vo);
        if (Constants.ITEM_TYPE_MATERIAL.equals(alert.getItemType())) {
            Material material = materialMapper.selectById(alert.getItemId());
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
            }
        } else if (Constants.ITEM_TYPE_PRODUCT.equals(alert.getItemType())) {
            Product product = productMapper.selectById(alert.getItemId());
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
            }
        }
        if (alert.getWarehouseId() != null) {
            Warehouse warehouse = warehouseMapper.selectById(alert.getWarehouseId());
            if (warehouse != null) {
                vo.setWarehouseName(warehouse.getWarehouseName());
            }
        }
        if (alert.getHandlerId() != null) {
            User user = userMapper.selectById(alert.getHandlerId());
            if (user != null) {
                vo.setHandlerName(user.getRealName());
            }
        }
        return vo;
    }
}
