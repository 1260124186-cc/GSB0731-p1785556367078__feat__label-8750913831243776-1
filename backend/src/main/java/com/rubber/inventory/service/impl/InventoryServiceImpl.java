package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.StockChangeContext;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 库存Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl extends ServiceImpl<InventoryMapper, Inventory> implements InventoryService {

    private static final String CACHE_STATISTICS_KEY = "inventory:statistics";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryAlertMapper inventoryAlertMapper;
    private final InventoryMovementService inventoryMovementService;
    private final BatchService batchService;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public PageResult<InventoryVO> page(QueryDTO queryDTO) {
        Page<Inventory> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LocalDateTime startTime = queryDTO.getStartDate() != null
                ? queryDTO.getStartDate().atStartOfDay() : null;
        LocalDateTime endTime = queryDTO.getEndDate() != null
                ? queryDTO.getEndDate().atTime(23, 59, 59) : null;

        IPage<Inventory> result = baseMapper.selectInventoryPage(
                page,
                queryDTO.getItemType(),
                queryDTO.getWarehouseId(),
                queryDTO.getItemId(),
                queryDTO.getBatchNo(),
                startTime,
                endTime,
                queryDTO.getSupplierId(),
                queryDTO.getBatchStatus(),
                queryDTO.getKeyword()
        );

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
        increaseStock(itemType, itemId, warehouseId, storageLocation, batchNo, quantity, unitPrice,
                shelfLifeDays, defaultAdjustContext(Constants.DIRECTION_IN, quantity));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                              String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays,
                              StockChangeContext context) {
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);
        BigDecimal beforeQuantity = BigDecimal.ZERO;

        if (inventory != null) {
            beforeQuantity = inventory.getQuantity();
            BigDecimal oldValue = beforeQuantity.multiply(
                    inventory.getAvgCost() == null ? BigDecimal.ZERO : inventory.getAvgCost());
            BigDecimal newValue = quantity.multiply(unitPrice == null ? BigDecimal.ZERO : unitPrice);
            BigDecimal newQuantity = beforeQuantity.add(quantity);
            BigDecimal newAvgCost = oldValue.add(newValue).divide(newQuantity, 4, RoundingMode.HALF_UP);

            inventory.setQuantity(newQuantity);
            inventory.setAvgCost(newAvgCost);
            this.updateById(inventory);
        } else {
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

        // 记录异动流水
        InventoryMovement movement = inventoryMovementService.recordMovement(
                inventory, beforeQuantity, Constants.DIRECTION_IN,
                resolveBizType(context, Constants.MOVEMENT_BIZ_ADJUST),
                null, quantity, unitPrice,
                context != null ? context.getRelatedBillType() : null,
                context != null ? context.getRelatedBillId() : null,
                context != null ? context.getRelatedBillNo() : null,
                context != null ? context.getOperatorId() : null,
                context != null ? context.getRemark() : null);

        // 更新批次档案
        Long supplierId = context != null ? context.getSupplierId() : null;
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            if (material != null) {
                shelfLifeDays = material.getShelfLifeDays();
            }
        }
        batchService.registerInbound(itemType, itemId, batchNo, warehouseId, storageLocation,
                quantity, unitPrice, supplierId, shelfLifeDays,
                context != null && Constants.MOVEMENT_BIZ_INBOUND.equals(context.getBizType())
                        ? context.getRelatedBillId() : null,
                context != null ? context.getRelatedBillNo() : null,
                inventory.getProductionDate(), inventory.getExpiryDate(),
                context != null ? context.getRemark() : null);

        // 实时预警
        triggerAlertsAfterChange(itemType, itemId, warehouseId, batchNo, inventory, movement);

        evictStatisticsCache();
        log.debug("库存增加: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity) {
        decreaseStock(itemType, itemId, warehouseId, batchNo, quantity,
                defaultAdjustContext(Constants.DIRECTION_OUT, quantity));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo,
                              BigDecimal quantity, StockChangeContext context) {
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);

        if (inventory == null || inventory.getQuantity().compareTo(quantity) < 0) {
            // FIFO 跨批次扣减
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
                    .map(Inventory::getQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (totalStock.compareTo(quantity) < 0) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                        "库存不足，当前: " + totalStock + ", 需要: " + quantity);
            }

            BigDecimal remaining = quantity;
            String bizType = resolveBizType(context, Constants.MOVEMENT_BIZ_ADJUST);
            for (Inventory inv : inventoryList) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;
                BigDecimal available = inv.getQuantity();
                BigDecimal beforeQty = available;
                BigDecimal deducted;
                if (available.compareTo(remaining) >= 0) {
                    deducted = remaining;
                    inv.setQuantity(available.subtract(remaining));
                    remaining = BigDecimal.ZERO;
                } else {
                    deducted = available;
                    inv.setQuantity(BigDecimal.ZERO);
                    remaining = remaining.subtract(available);
                }
                this.updateById(inv);

                // 每个批次单独记录异动
                InventoryMovement movement = inventoryMovementService.recordMovement(
                        inv, beforeQty, Constants.DIRECTION_OUT, bizType, null, deducted, inv.getAvgCost(),
                        context != null ? context.getRelatedBillType() : null,
                        context != null ? context.getRelatedBillId() : null,
                        context != null ? context.getRelatedBillNo() : null,
                        context != null ? context.getOperatorId() : null,
                        context != null ? context.getRemark() : null);

                batchService.registerOutbound(itemType, itemId, inv.getBatchNo(), deducted);
                triggerAlertsAfterChange(itemType, itemId, warehouseId, inv.getBatchNo(), inv, movement);
            }
        } else {
            BigDecimal beforeQuantity = inventory.getQuantity();
            inventory.setQuantity(beforeQuantity.subtract(quantity));
            this.updateById(inventory);

            String bizType = resolveBizType(context, Constants.MOVEMENT_BIZ_ADJUST);
            InventoryMovement movement = inventoryMovementService.recordMovement(
                    inventory, beforeQuantity, Constants.DIRECTION_OUT, bizType, null, quantity,
                    inventory.getAvgCost(),
                    context != null ? context.getRelatedBillType() : null,
                    context != null ? context.getRelatedBillId() : null,
                    context != null ? context.getRelatedBillNo() : null,
                    context != null ? context.getOperatorId() : null,
                    context != null ? context.getRemark() : null);

            batchService.registerOutbound(itemType, itemId, batchNo, quantity);
            triggerAlertsAfterChange(itemType, itemId, warehouseId, batchNo, inventory, movement);
        }

        evictStatisticsCache();
        log.debug("库存减少: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjustStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                            String batchNo, BigDecimal quantity, BigDecimal unitPrice,
                            String reason, Long operatorId) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) == 0) {
            throw new BusinessException("调整数量不能为0");
        }
        StockChangeContext context = StockChangeContext.of(
                Constants.MOVEMENT_BIZ_ADJUST, "INVENTORY_ADJUST", null, "ADJ-" + System.currentTimeMillis(),
                operatorId, reason);

        if (quantity.compareTo(BigDecimal.ZERO) > 0) {
            increaseStock(itemType, itemId, warehouseId, storageLocation, batchNo,
                    quantity, unitPrice != null ? unitPrice : BigDecimal.ZERO, null, context);
        } else {
            decreaseStock(itemType, itemId, warehouseId, batchNo, quantity.abs(), context);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> getStatistics() {
        try {
            Object cached = redisTemplate.opsForValue().get(CACHE_STATISTICS_KEY);
            if (cached instanceof Map) {
                return (Map<String, Object>) cached;
            }
        } catch (Exception e) {
            log.warn("读取库存统计缓存失败: {}", e.getMessage());
        }

        Map<String, Object> stats = doGetStatistics();
        try {
            redisTemplate.opsForValue().set(CACHE_STATISTICS_KEY, stats, CACHE_TTL);
        } catch (Exception e) {
            log.warn("写入库存统计缓存失败: {}", e.getMessage());
        }
        return stats;
    }

    private Map<String, Object> doGetStatistics() {
        Map<String, Object> stats = new HashMap<>();

        BigDecimal materialTotal = baseMapper.selectTotalQuantity(Constants.ITEM_TYPE_MATERIAL, null);
        stats.put("materialTotalQuantity", materialTotal);

        BigDecimal productTotal = baseMapper.selectTotalQuantity(Constants.ITEM_TYPE_PRODUCT, null);
        stats.put("productTotalQuantity", productTotal);

        List<Inventory> allInventory = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, 0)
        );

        BigDecimal materialValue = allInventory.stream()
                .filter(i -> Constants.ITEM_TYPE_MATERIAL.equals(i.getItemType()))
                .map(i -> i.getQuantity().multiply(i.getAvgCost() == null ? BigDecimal.ZERO : i.getAvgCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("materialTotalValue", materialValue);

        BigDecimal productValue = allInventory.stream()
                .filter(i -> Constants.ITEM_TYPE_PRODUCT.equals(i.getItemType()))
                .map(i -> i.getQuantity().multiply(i.getAvgCost() == null ? BigDecimal.ZERO : i.getAvgCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("productTotalValue", productValue);

        stats.put("alertCount", inventoryAlertMapper.countUnhandled());
        try {
            stats.put("movementCount", inventoryMovementService.count());
        } catch (Exception e) {
            stats.put("movementCount", 0L);
        }

        return stats;
    }

    @Override
    public void evictStatisticsCache() {
        try {
            redisTemplate.delete(CACHE_STATISTICS_KEY);
        } catch (Exception e) {
            log.warn("清除库存统计缓存失败: {}", e.getMessage());
        }
    }

    @Override
    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void checkInventoryAlerts() {
        log.info("开始检查库存预警...");

        // 原料库存不足
        List<Material> materials = materialMapper.selectList(
                new LambdaQueryWrapper<Material>()
                        .eq(Material::getDeleted, 0)
                        .eq(Material::getStatus, 1)
                        .isNotNull(Material::getMinStock)
        );
        for (Material material : materials) {
            BigDecimal currentStock = getAvailableStock(Constants.ITEM_TYPE_MATERIAL, material.getId(), null, null);
            if (currentStock.compareTo(material.getMinStock()) < 0) {
                String level = resolveLowStockLevel(currentStock, material.getMinStock());
                createAlert(null, Constants.ITEM_TYPE_MATERIAL, material.getId(), null, null,
                        Constants.ALERT_TYPE_LOW_STOCK, level,
                        "原料[" + material.getMaterialName() + "]库存不足，当前: " + currentStock + "，警戒线: " + material.getMinStock(),
                        material.getMinStock(), currentStock, Constants.ALERT_SOURCE_SCHEDULED);
            }
        }

        // 产品库存超限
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
                        Constants.ALERT_TYPE_OVER_STOCK, Constants.ALERT_LEVEL_WARNING,
                        "产品[" + product.getProductName() + "]库存超限，当前: " + currentStock + "，上限: " + product.getMaxStock(),
                        product.getMaxStock(), currentStock, Constants.ALERT_SOURCE_SCHEDULED);
            }
        }

        // 即将过期（按批次/库存维度）
        int expiryDays = getExpiryAlertDays();
        List<Inventory> expiringInventory = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, 0)
                        .isNotNull(Inventory::getExpiryDate)
                        .le(Inventory::getExpiryDate, LocalDate.now().plusDays(expiryDays))
        );
        for (Inventory inventory : expiringInventory) {
            long daysToExpiry = ChronoUnit.DAYS.between(LocalDate.now(), inventory.getExpiryDate());
            String itemName = getItemName(inventory.getItemType(), inventory.getItemId());
            String level = daysToExpiry <= 7 ? Constants.ALERT_LEVEL_CRITICAL : Constants.ALERT_LEVEL_WARNING;
            createAlert(inventory.getId(), inventory.getItemType(), inventory.getItemId(),
                    inventory.getWarehouseId(), inventory.getBatchNo(),
                    Constants.ALERT_TYPE_EXPIRING, level,
                    "物料[" + itemName + "]批次[" + inventory.getBatchNo() + "]将在" + daysToExpiry + "天后过期",
                    null, inventory.getQuantity(), Constants.ALERT_SOURCE_SCHEDULED);
        }

        log.info("库存预警检查完成");
    }

    /**
     * 库存变动后实时触发预警
     */
    private void triggerAlertsAfterChange(String itemType, Long itemId, Long warehouseId,
                                          String batchNo, Inventory inventory, InventoryMovement movement) {
        if (inventory == null) return;

        // 异常异动/重复操作预警
        if (movement != null && (Constants.CHANGE_TYPE_ABNORMAL.equals(movement.getChangeType())
                || Constants.CHANGE_TYPE_DUPLICATE.equals(movement.getChangeType()))) {
            String typeName = Constants.CHANGE_TYPE_ABNORMAL.equals(movement.getChangeType())
                    ? "异常波动" : "重复操作";
            createAlert(inventory.getId(), itemType, itemId, warehouseId, batchNo,
                    Constants.ALERT_TYPE_ABNORMAL_MOVEMENT, Constants.ALERT_LEVEL_CRITICAL,
                    "物料[" + movement.getItemName() + "]批次[" + batchNo + "]发生" + typeName
                            + "，变动数量: " + movement.getQuantity(),
                    null, inventory.getQuantity(), Constants.ALERT_SOURCE_STOCK_CHANGE);
        }

        // 原料库存不足实时检查
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            if (material != null && material.getMinStock() != null) {
                BigDecimal currentStock = getAvailableStock(itemType, itemId, null, null);
                if (currentStock.compareTo(material.getMinStock()) < 0) {
                    String level = resolveLowStockLevel(currentStock, material.getMinStock());
                    createAlert(null, itemType, itemId, warehouseId, batchNo,
                            Constants.ALERT_TYPE_LOW_STOCK, level,
                            "原料[" + material.getMaterialName() + "]库存不足，当前: " + currentStock
                                    + "，警戒线: " + material.getMinStock(),
                            material.getMinStock(), currentStock, Constants.ALERT_SOURCE_STOCK_CHANGE);
                }
            }
        }

        // 产品库存超限实时检查
        if (Constants.ITEM_TYPE_PRODUCT.equals(itemType)) {
            Product product = productMapper.selectById(itemId);
            if (product != null && product.getMaxStock() != null) {
                BigDecimal currentStock = getAvailableStock(itemType, itemId, null, null);
                if (currentStock.compareTo(product.getMaxStock()) > 0) {
                    createAlert(null, itemType, itemId, warehouseId, batchNo,
                            Constants.ALERT_TYPE_OVER_STOCK, Constants.ALERT_LEVEL_WARNING,
                            "产品[" + product.getProductName() + "]库存超限，当前: " + currentStock
                                    + "，上限: " + product.getMaxStock(),
                            product.getMaxStock(), currentStock, Constants.ALERT_SOURCE_STOCK_CHANGE);
                }
            }
        }
    }

    private void createAlert(Long inventoryId, String itemType, Long itemId, Long warehouseId, String batchNo,
                             String alertType, String alertLevel, String message,
                             BigDecimal threshold, BigDecimal currentQuantity, String source) {
        // 去重：相同物料+类型+批次存在未处理预警则不重复创建
        long count = inventoryAlertMapper.countExistingUnhandled(itemType, itemId, alertType, batchNo);
        if (count > 0) {
            return;
        }

        InventoryAlert alert = new InventoryAlert();
        alert.setInventoryId(inventoryId);
        alert.setItemType(itemType);
        alert.setItemId(itemId);
        alert.setWarehouseId(warehouseId);
        alert.setBatchNo(batchNo);
        alert.setAlertType(alertType);
        alert.setAlertLevel(alertLevel);
        alert.setAlertMessage(message);
        alert.setThresholdValue(threshold);
        alert.setCurrentQuantity(currentQuantity);
        alert.setSource(source);
        alert.setStatus(Constants.ALERT_STATUS_PENDING);
        alert.setIsHandled(0);
        alert.setAlertTime(LocalDateTime.now());
        inventoryAlertMapper.insert(alert);
        log.warn("创建库存预警[{}]: {}", alertLevel, message);
    }

    private String resolveLowStockLevel(BigDecimal current, BigDecimal threshold) {
        if (threshold == null || threshold.compareTo(BigDecimal.ZERO) <= 0) {
            return Constants.ALERT_LEVEL_WARNING;
        }
        BigDecimal ratio = current.divide(threshold, 4, RoundingMode.HALF_UP);
        if (ratio.compareTo(new BigDecimal("0.5")) <= 0) {
            return Constants.ALERT_LEVEL_CRITICAL;
        } else if (ratio.compareTo(new BigDecimal("0.8")) <= 0) {
            return Constants.ALERT_LEVEL_WARNING;
        }
        return Constants.ALERT_LEVEL_INFO;
    }

    private int getExpiryAlertDays() {
        try {
            // 默认30天，可从系统配置读取
            return 30;
        } catch (Exception e) {
            return 30;
        }
    }

    private String resolveBizType(StockChangeContext context, String defaultType) {
        if (context != null && StringUtils.hasText(context.getBizType())) {
            return context.getBizType();
        }
        return defaultType;
    }

    private StockChangeContext defaultAdjustContext(String direction, BigDecimal quantity) {
        String bizType = Constants.DIRECTION_IN.equals(direction)
                ? Constants.MOVEMENT_BIZ_ADJUST : Constants.MOVEMENT_BIZ_ADJUST;
        return StockChangeContext.of(bizType, "INVENTORY_ADJUST", null,
                "ADJ-" + System.currentTimeMillis(), null, "库存调整");
    }

    private InventoryVO convertToVO(Inventory inventory) {
        InventoryVO vo = new InventoryVO();
        BeanUtils.copyProperties(inventory, vo);

        if (Constants.ITEM_TYPE_MATERIAL.equals(inventory.getItemType())) {
            Material material = materialMapper.selectById(inventory.getItemId());
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
                vo.setUnit(material.getUnit());
                vo.setSpecification(material.getSpec());
            }
        } else {
            Product product = productMapper.selectById(inventory.getItemId());
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
                vo.setUnit(product.getUnit());
                vo.setSpecification(product.getSpec());
            }
        }

        Warehouse warehouse = warehouseMapper.selectById(inventory.getWarehouseId());
        if (warehouse != null) {
            vo.setWarehouseName(warehouse.getWarehouseName());
        }

        vo.setTotalValue(inventory.getQuantity().multiply(
                inventory.getAvgCost() == null ? BigDecimal.ZERO : inventory.getAvgCost()));

        if (inventory.getExpiryDate() != null) {
            vo.setDaysToExpiry((int) ChronoUnit.DAYS.between(LocalDate.now(), inventory.getExpiryDate()));
        }

        // 批次状态
        if (inventory.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            vo.setBatchStatus(Constants.BATCH_STATUS_CONSUMED);
        } else if (inventory.getExpiryDate() != null
                && !inventory.getExpiryDate().isAfter(LocalDate.now())) {
            vo.setBatchStatus(Constants.BATCH_STATUS_EXPIRED);
        } else {
            vo.setBatchStatus(Constants.BATCH_STATUS_NORMAL);
        }

        // 是否存在未处理预警
        long alertCount = inventoryAlertMapper.selectCount(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getItemType, inventory.getItemType())
                        .eq(InventoryAlert::getItemId, inventory.getItemId())
                        .eq(inventory.getBatchNo() != null, InventoryAlert::getBatchNo, inventory.getBatchNo())
                        .eq(InventoryAlert::getIsHandled, 0)
                        .eq(InventoryAlert::getDeleted, 0));
        vo.setHasAlert(alertCount > 0);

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
