package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.StockDeductionDetail;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 库存Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl extends ServiceImpl<InventoryMapper, Inventory> implements InventoryService {

    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryAlertMapper inventoryAlertMapper;
    private final BatchService batchService;

    @Override
    public PageResult<InventoryVO> page(QueryDTO queryDTO) {
        Page<Inventory> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(Inventory::getItemType, queryDTO.getItemType());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(Inventory::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Inventory::getBatchNo, queryDTO.getKeyword());
        }

        wrapper.eq(Inventory::getDeleted, 0)
                .gt(Inventory::getQuantity, 0)
                .orderByDesc(Inventory::getUpdateTime);

        Page<Inventory> result = this.page(page, wrapper);

        List<InventoryVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public List<Map<String, Object>> getMaterialInventorySummary() {
        return baseMapper.selectMaterialInventorySummary();
    }

    @Override
    public List<Map<String, Object>> getProductInventorySummary() {
        return baseMapper.selectProductInventorySummary();
    }

    @Override
    public List<InventoryVO> getByWarehouse(Long warehouseId) {
        List<Inventory> list = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getWarehouseId, warehouseId)
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, 0)
        );
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public BigDecimal getAvailableStock(String itemType, Long itemId, Long warehouseId, String batchNo) {
        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Inventory::getItemType, itemType)
                .eq(Inventory::getItemId, itemId)
                .eq(Inventory::getDeleted, 0)
                .gt(Inventory::getQuantity, BigDecimal.ZERO);

        if (warehouseId != null) {
            wrapper.eq(Inventory::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(batchNo)) {
            wrapper.eq(Inventory::getBatchNo, batchNo);
        }

        List<Inventory> list = this.list(wrapper);
        return list.stream()
                .map(Inventory::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                              String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays) {
        // 查找现有库存记录
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);

        if (inventory != null) {
            // 计算新的平均成本
            BigDecimal oldValue = inventory.getQuantity().multiply(inventory.getAvgCost());
            BigDecimal newValue = quantity.multiply(unitPrice);
            BigDecimal newQuantity = inventory.getQuantity().add(quantity);
            BigDecimal newAvgCost = oldValue.add(newValue).divide(newQuantity, 4, RoundingMode.HALF_UP);

            inventory.setQuantity(newQuantity);
            inventory.setAvgCost(newAvgCost);
            this.updateById(inventory);
        } else {
            // 创建新的库存记录
            inventory = new Inventory();
            inventory.setItemType(itemType);
            inventory.setItemId(itemId);
            inventory.setWarehouseId(warehouseId);
            inventory.setStorageLocation(storageLocation);
            inventory.setBatchNo(batchNo);
            inventory.setQuantity(quantity);
            inventory.setAvgCost(unitPrice);
            inventory.setProductionDate(LocalDate.now());

            if (shelfLifeDays != null && shelfLifeDays > 0) {
                inventory.setExpiryDate(LocalDate.now().plusDays(shelfLifeDays));
            }

            this.save(inventory);
        }

        log.debug("库存增加: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity) {
        // 先尝试精确匹配批次号
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);

        // 如果没有找到精确匹配的批次，尝试从该仓库该物料的任意批次扣减
        if (inventory == null || inventory.getQuantity().compareTo(quantity) < 0) {
            // 查找该仓库该物料的所有库存记录
            List<Inventory> inventoryList = this.list(
                    new LambdaQueryWrapper<Inventory>()
                            .eq(Inventory::getItemType, itemType)
                            .eq(Inventory::getItemId, itemId)
                            .eq(Inventory::getWarehouseId, warehouseId)
                            .eq(Inventory::getDeleted, 0)
                            .gt(Inventory::getQuantity, BigDecimal.ZERO)
                            .orderByAsc(Inventory::getExpiryDate) // 先出库快过期的
            );

            if (inventoryList.isEmpty()) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, "库存记录不存在");
            }

            // 计算总库存
            BigDecimal totalStock = inventoryList.stream()
                    .map(Inventory::getQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (totalStock.compareTo(quantity) < 0) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                        "库存不足，当前: " + totalStock + ", 需要: " + quantity);
            }

            // 按FIFO原则扣减库存
            BigDecimal remaining = quantity;
            for (Inventory inv : inventoryList) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

                BigDecimal available = inv.getQuantity();
                if (available.compareTo(remaining) >= 0) {
                    inv.setQuantity(available.subtract(remaining));
                    remaining = BigDecimal.ZERO;
                } else {
                    inv.setQuantity(BigDecimal.ZERO);
                    remaining = remaining.subtract(available);
                }
                this.updateById(inv);
            }
        } else {
            // 精确匹配成功，直接扣减
            inventory.setQuantity(inventory.getQuantity().subtract(quantity));
            this.updateById(inventory);
        }

        log.debug("库存减少: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<StockDeductionDetail> decreaseStockWithDetails(String itemType, Long itemId,
                                                                 Long warehouseId, String batchNo,
                                                                 BigDecimal quantity) {
        List<StockDeductionDetail> details = new ArrayList<>();

        if (StringUtils.hasText(batchNo)) {
            Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);
            if (inventory == null || inventory.getQuantity().compareTo(quantity) < 0) {
                if (inventory != null) {
                    throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                            "批次[" + batchNo + "]库存不足，当前: " +
                                    (inventory != null ? inventory.getQuantity() : 0) + ", 需要: " + quantity);
                }
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, "批次库存记录不存在: " + batchNo);
            }
            BigDecimal before = inventory.getQuantity();
            inventory.setQuantity(before.subtract(quantity));
            this.updateById(inventory);
            details.add(new StockDeductionDetail(inventory.getId(), batchNo,
                    inventory.getStorageLocation(), before, quantity,
                    inventory.getQuantity(), inventory.getAvgCost()));
            return details;
        }

        List<Inventory> inventoryList = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getItemType, itemType)
                        .eq(Inventory::getItemId, itemId)
                        .eq(Inventory::getWarehouseId, warehouseId)
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, BigDecimal.ZERO)
                        .orderByAsc(Inventory::getExpiryDate)
        );

        if (inventoryList.isEmpty()) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, "库存记录不存在");
        }

        BigDecimal totalStock = inventoryList.stream()
                .map(Inventory::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalStock.compareTo(quantity) < 0) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "库存不足，当前: " + totalStock + ", 需要: " + quantity);
        }

        BigDecimal remaining = quantity;
        for (Inventory inv : inventoryList) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

            BigDecimal before = inv.getQuantity();
            BigDecimal deduct = before.min(remaining);
            inv.setQuantity(before.subtract(deduct));
            remaining = remaining.subtract(deduct);
            this.updateById(inv);

            details.add(new StockDeductionDetail(inv.getId(), inv.getBatchNo(),
                    inv.getStorageLocation(), before, deduct,
                    inv.getQuantity(), inv.getAvgCost()));
        }

        log.debug("FIFO拆批扣减完成: 共涉及{}个批次, 总扣减{}", details.size(), quantity);
        return details;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void triggerRealtimeAlertCheck(String itemType, Long itemId, Long warehouseId, String batchNo) {
        try {
            if (Constants.ITEM_TYPE_MATERIAL.equals(itemType) && itemId != null) {
                Material material = materialMapper.selectById(itemId);
                if (material != null && material.getMinStock() != null) {
                    BigDecimal currentStock = getAvailableStock(itemType, itemId, warehouseId, null);
                    if (currentStock.compareTo(material.getMinStock()) < 0) {
                        String level = calculateLowStockLevel(currentStock, material.getMinStock());
                        createAlert(null, itemType, itemId, warehouseId, batchNo,
                                Constants.ALERT_TYPE_LOW_STOCK, level,
                                material.getMinStock(), currentStock,
                                "库存低于警戒线" + material.getMinStock(),
                                "原料[" + material.getMaterialName() + "]库存不足，当前: " + currentStock + "，警戒线: " + material.getMinStock(),
                                Constants.ALERT_SOURCE_REALTIME);
                    }
                }
            } else if (Constants.ITEM_TYPE_PRODUCT.equals(itemType) && itemId != null) {
                Product product = productMapper.selectById(itemId);
                if (product != null && product.getMaxStock() != null) {
                    BigDecimal currentStock = getAvailableStock(itemType, itemId, warehouseId, null);
                    if (currentStock.compareTo(product.getMaxStock()) > 0) {
                        createAlert(null, itemType, itemId, warehouseId, batchNo,
                                Constants.ALERT_TYPE_OVER_STOCK, Constants.ALERT_LEVEL_HIGH,
                                product.getMaxStock(), currentStock,
                                "库存超过上限" + product.getMaxStock(),
                                "产品[" + product.getProductName() + "]库存超限，当前: " + currentStock + "，上限: " + product.getMaxStock(),
                                Constants.ALERT_SOURCE_REALTIME);
                    }
                }
            }
        } catch (Exception e) {
            log.error("实时预警检查失败: {}", e.getMessage(), e);
        }
    }

    @Override
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 原料库存统计
        BigDecimal materialTotal = baseMapper.selectTotalQuantity(Constants.ITEM_TYPE_MATERIAL, null);
        stats.put("materialTotalQuantity", materialTotal);

        // 产品库存统计
        BigDecimal productTotal = baseMapper.selectTotalQuantity(Constants.ITEM_TYPE_PRODUCT, null);
        stats.put("productTotalQuantity", productTotal);

        // 计算库存总值
        List<Inventory> allInventory = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, 0)
        );

        BigDecimal materialValue = allInventory.stream()
                .filter(i -> Constants.ITEM_TYPE_MATERIAL.equals(i.getItemType()))
                .map(i -> i.getQuantity().multiply(i.getAvgCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("materialTotalValue", materialValue);

        BigDecimal productValue = allInventory.stream()
                .filter(i -> Constants.ITEM_TYPE_PRODUCT.equals(i.getItemType()))
                .map(i -> i.getQuantity().multiply(i.getAvgCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("productTotalValue", productValue);

        // 预警数量
        int alertCount = inventoryAlertMapper.countUnhandled();
        stats.put("alertCount", alertCount);

        return stats;
    }

    @Override
    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void checkInventoryAlerts() {
        log.info("开始检查库存预警...");

        List<Material> materials = materialMapper.selectList(
                new LambdaQueryWrapper<Material>()
                        .eq(Material::getDeleted, 0)
                        .eq(Material::getStatus, 1)
                        .isNotNull(Material::getMinStock)
        );

        for (Material material : materials) {
            List<Inventory> inventories = this.list(
                    new LambdaQueryWrapper<Inventory>()
                            .eq(Inventory::getItemType, Constants.ITEM_TYPE_MATERIAL)
                            .eq(Inventory::getItemId, material.getId())
                            .eq(Inventory::getDeleted, 0)
                            .gt(Inventory::getQuantity, BigDecimal.ZERO)
            );
            BigDecimal totalStock = inventories.stream()
                    .map(Inventory::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalStock.compareTo(material.getMinStock()) < 0) {
                String level = calculateLowStockLevel(totalStock, material.getMinStock());
                createAlert(null, Constants.ITEM_TYPE_MATERIAL, material.getId(), null, null,
                        Constants.ALERT_TYPE_LOW_STOCK, level,
                        material.getMinStock(), totalStock,
                        "库存低于警戒线" + material.getMinStock(),
                        "原料[" + material.getMaterialName() + "]库存不足，当前: " + totalStock + "，警戒线: " + material.getMinStock(),
                        Constants.ALERT_SOURCE_SCHEDULED);
            }
        }

        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getDeleted, 0)
                        .eq(Product::getStatus, 1)
                        .isNotNull(Product::getMaxStock)
        );

        for (Product product : products) {
            BigDecimal currentStock = getAvailableStock(Constants.ITEM_TYPE_PRODUCT, product.getId(), null, null);
            if (currentStock.compareTo(product.getMaxStock()) > 0) {
                createAlert(null, Constants.ITEM_TYPE_PRODUCT, product.getId(), null, null,
                        Constants.ALERT_TYPE_OVER_STOCK, Constants.ALERT_LEVEL_HIGH,
                        product.getMaxStock(), currentStock,
                        "库存超过上限" + product.getMaxStock(),
                        "产品[" + product.getProductName() + "]库存超限，当前: " + currentStock + "，上限: " + product.getMaxStock(),
                        Constants.ALERT_SOURCE_SCHEDULED);
            }
        }

        List<Inventory> expiringInventory = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, 0)
                        .isNotNull(Inventory::getExpiryDate)
                        .le(Inventory::getExpiryDate, LocalDate.now().plusDays(30))
        );

        for (Inventory inventory : expiringInventory) {
            long daysToExpiry = ChronoUnit.DAYS.between(LocalDate.now(), inventory.getExpiryDate());
            String itemName = getItemName(inventory.getItemType(), inventory.getItemId());
            String level = daysToExpiry <= 7 ? Constants.ALERT_LEVEL_CRITICAL :
                    (daysToExpiry <= 15 ? Constants.ALERT_LEVEL_HIGH : Constants.ALERT_LEVEL_MEDIUM);
            createAlert(inventory.getId(), inventory.getItemType(), inventory.getItemId(),
                    inventory.getWarehouseId(), inventory.getBatchNo(),
                    Constants.ALERT_TYPE_EXPIRING, level,
                    new BigDecimal(30), new BigDecimal(daysToExpiry),
                    "30天内即将过期",
                    "物料[" + itemName + "]批次[" + inventory.getBatchNo() + "]将在" + daysToExpiry + "天后过期",
                    Constants.ALERT_SOURCE_SCHEDULED);
        }

        log.info("库存预警检查完成");
    }

    private String calculateLowStockLevel(BigDecimal current, BigDecimal threshold) {
        if (threshold.compareTo(BigDecimal.ZERO) <= 0) return Constants.ALERT_LEVEL_MEDIUM;
        BigDecimal ratio = current.divide(threshold, 4, RoundingMode.HALF_UP);
        if (ratio.compareTo(new BigDecimal("0.2")) <= 0) return Constants.ALERT_LEVEL_CRITICAL;
        if (ratio.compareTo(new BigDecimal("0.5")) <= 0) return Constants.ALERT_LEVEL_HIGH;
        if (ratio.compareTo(new BigDecimal("0.8")) <= 0) return Constants.ALERT_LEVEL_MEDIUM;
        return Constants.ALERT_LEVEL_LOW;
    }

    private void createAlert(Long inventoryId, String itemType, Long itemId,
                              Long warehouseId, String batchNo,
                              String alertType, String alertLevel,
                              BigDecimal thresholdValue, BigDecimal currentValue,
                              String triggerCondition, String message, String alertSource) {
        LambdaQueryWrapper<InventoryAlert> countWrapper = new LambdaQueryWrapper<InventoryAlert>()
                .eq(InventoryAlert::getItemType, itemType)
                .eq(InventoryAlert::getItemId, itemId)
                .eq(InventoryAlert::getAlertType, alertType)
                .eq(InventoryAlert::getIsHandled, 0)
                .eq(InventoryAlert::getDeleted, 0);
        if (warehouseId != null) countWrapper.eq(InventoryAlert::getWarehouseId, warehouseId);
        if (StringUtils.hasText(batchNo)) countWrapper.eq(InventoryAlert::getBatchNo, batchNo);

        long count = inventoryAlertMapper.selectCount(countWrapper);

        if (count == 0) {
            InventoryAlert alert = new InventoryAlert();
            alert.setInventoryId(inventoryId);
            alert.setItemType(itemType);
            alert.setItemId(itemId);
            alert.setWarehouseId(warehouseId);
            alert.setBatchNo(batchNo);
            alert.setAlertType(alertType);
            alert.setAlertLevel(alertLevel);
            alert.setThresholdValue(thresholdValue);
            alert.setCurrentValue(currentValue);
            alert.setTriggerCondition(triggerCondition);
            alert.setAlertMessage(message);
            alert.setAlertSource(alertSource);
            alert.setIsHandled(0);
            alert.setHandleStatus(Constants.HANDLE_STATUS_PENDING);
            alert.setAlertTime(LocalDateTime.now());
            inventoryAlertMapper.insert(alert);

            log.warn("创建库存预警[{}]: {}", alertLevel, message);
        }
    }

    private InventoryVO convertToVO(Inventory inventory) {
        InventoryVO vo = new InventoryVO();
        BeanUtils.copyProperties(inventory, vo);

        // 获取物料信息
        if (Constants.ITEM_TYPE_MATERIAL.equals(inventory.getItemType())) {
            Material material = materialMapper.selectById(inventory.getItemId());
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
                vo.setUnit(material.getUnit());
            }
        } else {
            Product product = productMapper.selectById(inventory.getItemId());
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
                vo.setUnit(product.getUnit());
            }
        }

        // 获取仓库名称
        Warehouse warehouse = warehouseMapper.selectById(inventory.getWarehouseId());
        if (warehouse != null) {
            vo.setWarehouseName(warehouse.getWarehouseName());
        }

        // 计算总价值
        vo.setTotalValue(inventory.getQuantity().multiply(inventory.getAvgCost()));

        // 计算距离过期天数
        if (inventory.getExpiryDate() != null) {
            vo.setDaysToExpiry((int) ChronoUnit.DAYS.between(LocalDate.now(), inventory.getExpiryDate()));
        }

        return vo;
    }

    private String getItemName(String itemType, Long itemId) {
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            return material != null ? material.getMaterialName() : "未知原料";
        } else {
            Product product = productMapper.selectById(itemId);
            return product != null ? product.getProductName() : "未知产品";
        }
    }
}
