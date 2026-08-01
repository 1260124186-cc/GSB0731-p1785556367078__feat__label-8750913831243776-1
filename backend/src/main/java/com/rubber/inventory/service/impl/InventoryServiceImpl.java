package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.MovementContext;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.InventoryAlertService;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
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
    private final InventoryMovementMapper inventoryMovementMapper;
    private final InventoryMovementService inventoryMovementService;
    private final InventoryAlertService inventoryAlertService;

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
        // 仅看存在未处理预警的库存（按 物料+仓库 且 批次匹配或仓库级预警 判定）
        if (Boolean.TRUE.equals(queryDTO.getHasAlert())) {
            wrapper.exists("SELECT 1 FROM biz_inventory_alert a WHERE a.item_type = biz_inventory.item_type " +
                    "AND a.item_id = biz_inventory.item_id AND a.warehouse_id = biz_inventory.warehouse_id " +
                    "AND (a.batch_no = biz_inventory.batch_no OR a.batch_no IS NULL) " +
                    "AND a.is_handled = 0 AND a.deleted = 0");
        }
        // 仅看存在异常异动的库存（按 物料+仓库+批次 判定）
        if (Boolean.TRUE.equals(queryDTO.getHasAnomaly())) {
            wrapper.exists("SELECT 1 FROM biz_inventory_movement m WHERE m.item_type = biz_inventory.item_type " +
                    "AND m.item_id = biz_inventory.item_id AND m.warehouse_id = biz_inventory.warehouse_id " +
                    "AND m.batch_no = biz_inventory.batch_no AND m.anomaly_type <> 'NORMAL' AND m.deleted = 0");
        }
        // 规格：按 物料/产品 规格模糊匹配
        if (StringUtils.hasText(queryDTO.getSpec())) {
            String specLike = "%" + queryDTO.getSpec() + "%";
            wrapper.and(w -> w
                    .exists("SELECT 1 FROM biz_material bm WHERE bm.id = biz_inventory.item_id " +
                            "AND biz_inventory.item_type = 'MATERIAL' AND bm.spec LIKE {0} AND bm.deleted = 0", specLike)
                    .or()
                    .exists("SELECT 1 FROM biz_product bp WHERE bp.id = biz_inventory.item_id " +
                            "AND biz_inventory.item_type = 'PRODUCT' AND bp.spec LIKE {0} AND bp.deleted = 0", specLike));
        }
        // 供应商 / 入库时间：按 物料入库单（item+批次）关联判定（原料批次维度）
        if (queryDTO.getSupplierId() != null || queryDTO.getStartDate() != null || queryDTO.getEndDate() != null) {
            StringBuilder entryExists = new StringBuilder(
                    "SELECT 1 FROM biz_material_entry e WHERE e.material_id = biz_inventory.item_id " +
                    "AND e.batch_no = biz_inventory.batch_no AND biz_inventory.item_type = 'MATERIAL' AND e.deleted = 0");
            java.util.List<Object> params = new java.util.ArrayList<>();
            int idx = 0;
            if (queryDTO.getSupplierId() != null) {
                entryExists.append(" AND e.supplier_id = {").append(idx++).append("}");
                params.add(queryDTO.getSupplierId());
            }
            if (queryDTO.getStartDate() != null) {
                entryExists.append(" AND e.entry_date >= {").append(idx++).append("}");
                params.add(queryDTO.getStartDate());
            }
            if (queryDTO.getEndDate() != null) {
                entryExists.append(" AND e.entry_date <= {").append(idx++).append("}");
                params.add(queryDTO.getEndDate());
            }
            wrapper.exists(entryExists.toString(), params.toArray());
        }
        // 有效状态（批次状态）：由数量 + 过期日期推导
        applyBatchStatusFilter(wrapper, queryDTO.getBatchStatus());

        wrapper.eq(Inventory::getDeleted, 0)
                .orderByDesc(Inventory::getUpdateTime);
        // DEPLETED 需要放开"数量>0"限制，其余仍只看有库存的记录
        if (!Constants.BATCH_STATUS_DEPLETED.equals(queryDTO.getBatchStatus())) {
            wrapper.gt(Inventory::getQuantity, 0);
        }

        Page<Inventory> result = this.page(page, wrapper);

        List<InventoryVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    /** 按批次有效状态追加库存查询条件 */
    private void applyBatchStatusFilter(LambdaQueryWrapper<Inventory> wrapper, String batchStatus) {
        if (!StringUtils.hasText(batchStatus)) {
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDate near = today.plusDays(30);
        switch (batchStatus) {
            case Constants.BATCH_STATUS_DEPLETED:
                wrapper.le(Inventory::getQuantity, 0);
                break;
            case Constants.BATCH_STATUS_EXPIRED:
                wrapper.isNotNull(Inventory::getExpiryDate).lt(Inventory::getExpiryDate, today);
                break;
            case Constants.BATCH_STATUS_NEAR_EXPIRY:
                wrapper.isNotNull(Inventory::getExpiryDate)
                        .ge(Inventory::getExpiryDate, today)
                        .le(Inventory::getExpiryDate, near);
                break;
            case Constants.BATCH_STATUS_NORMAL:
                wrapper.and(w -> w.isNull(Inventory::getExpiryDate).or().gt(Inventory::getExpiryDate, near));
                break;
            default:
                break;
        }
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
        increaseStock(itemType, itemId, warehouseId, storageLocation, batchNo, quantity, unitPrice, shelfLifeDays, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                              String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays,
                              MovementContext context) {
        // 查找现有库存记录
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);

        BigDecimal beforeQty;
        BigDecimal afterQty;
        if (inventory != null) {
            // 计算新的平均成本
            beforeQty = inventory.getQuantity();
            BigDecimal oldValue = inventory.getQuantity().multiply(inventory.getAvgCost());
            BigDecimal newValue = quantity.multiply(unitPrice);
            BigDecimal newQuantity = inventory.getQuantity().add(quantity);
            BigDecimal newAvgCost = oldValue.add(newValue).divide(newQuantity, 4, RoundingMode.HALF_UP);

            inventory.setQuantity(newQuantity);
            inventory.setAvgCost(newAvgCost);
            this.updateById(inventory);
            afterQty = newQuantity;
        } else {
            // 创建新的库存记录
            beforeQty = BigDecimal.ZERO;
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
            afterQty = quantity;
        }

        log.debug("库存增加: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);

        // 记录异动流水 + 实时预警
        if (context != null) {
            inventoryMovementService.recordMovement(itemType, itemId, warehouseId, storageLocation, batchNo,
                    Constants.MOVEMENT_DIRECTION_IN, quantity, beforeQty, afterQty, unitPrice, context);
            inventoryAlertService.realtimeCheck(itemType, itemId, warehouseId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity) {
        decreaseStock(itemType, itemId, warehouseId, batchNo, quantity, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity,
                              MovementContext context) {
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
                BigDecimal deducted;
                if (available.compareTo(remaining) >= 0) {
                    inv.setQuantity(available.subtract(remaining));
                    deducted = remaining;
                    remaining = BigDecimal.ZERO;
                } else {
                    inv.setQuantity(BigDecimal.ZERO);
                    deducted = available;
                    remaining = remaining.subtract(available);
                }
                this.updateById(inv);
                // 每个被扣减的批次记录一笔异动
                recordDecreaseMovement(context, itemType, itemId, warehouseId, inv.getStorageLocation(),
                        inv.getBatchNo(), deducted, available, inv.getQuantity(), inv.getAvgCost());
            }
        } else {
            // 精确匹配成功，直接扣减
            BigDecimal before = inventory.getQuantity();
            inventory.setQuantity(inventory.getQuantity().subtract(quantity));
            this.updateById(inventory);
            recordDecreaseMovement(context, itemType, itemId, warehouseId, inventory.getStorageLocation(),
                    inventory.getBatchNo(), quantity, before, inventory.getQuantity(), inventory.getAvgCost());
        }

        log.debug("库存减少: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);

        // 实时预警（出库/减少后判定阈值）
        if (context != null) {
            inventoryAlertService.realtimeCheck(itemType, itemId, warehouseId);
        }
    }

    private void recordDecreaseMovement(MovementContext context, String itemType, Long itemId, Long warehouseId,
                                        String storageLocation, String batchNo, BigDecimal deducted,
                                        BigDecimal beforeQty, BigDecimal afterQty, BigDecimal unitPrice) {
        if (context == null) {
            return;
        }
        inventoryMovementService.recordMovement(itemType, itemId, warehouseId, storageLocation, batchNo,
                Constants.MOVEMENT_DIRECTION_OUT, deducted, beforeQty, afterQty, unitPrice, context);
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
    @Scheduled(cron = "0 0 8 * * ?") // 每天早上8点执行
    @Transactional(rollbackFor = Exception.class)
    public void checkInventoryAlerts() {
        log.info("开始检查库存预警...");

        // 检查原料库存不足（按仓库判定）
        List<Material> materials = materialMapper.selectList(
                new LambdaQueryWrapper<Material>()
                        .eq(Material::getDeleted, 0)
                        .eq(Material::getStatus, 1)
                        .isNotNull(Material::getMinStock)
        );

        for (Material material : materials) {
            for (Long warehouseId : baseMapper.selectWarehouseIdsByItem(Constants.ITEM_TYPE_MATERIAL, material.getId())) {
                inventoryAlertService.realtimeCheck(Constants.ITEM_TYPE_MATERIAL, material.getId(), warehouseId);
            }
        }

        // 检查产品库存超限（按仓库判定）
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getDeleted, 0)
                        .eq(Product::getStatus, 1)
                        .isNotNull(Product::getMaxStock)
        );

        for (Product product : products) {
            for (Long warehouseId : baseMapper.selectWarehouseIdsByItem(Constants.ITEM_TYPE_PRODUCT, product.getId())) {
                inventoryAlertService.realtimeCheck(Constants.ITEM_TYPE_PRODUCT, product.getId(), warehouseId);
            }
        }

        // 检查即将过期的库存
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
            inventoryAlertService.createAlert(inventory.getId(), inventory.getItemType(), inventory.getItemId(),
                    inventory.getWarehouseId(), inventory.getBatchNo(),
                    Constants.ALERT_TYPE_EXPIRING, Constants.ALERT_SOURCE_SCHEDULED, Constants.ALERT_LEVEL_WARNING,
                    "距离过期 <= 30 天", inventory.getQuantity(), null,
                    "物料[" + itemName + "]批次[" + inventory.getBatchNo() + "]将在" + daysToExpiry + "天后过期");
        }

        log.info("库存预警检查完成");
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

        // 预警/异常标记（按 物料+仓库+批次 判定）
        vo.setHasAlert(hasUnhandledAlert(inventory));
        vo.setHasAnomaly(hasAnomalyMovement(inventory));

        return vo;
    }

    /** 该库存对应的物料+仓库(+批次或仓库级)是否存在未处理预警 */
    private boolean hasUnhandledAlert(Inventory inventory) {
        LambdaQueryWrapper<InventoryAlert> wrapper = new LambdaQueryWrapper<InventoryAlert>()
                .eq(InventoryAlert::getItemType, inventory.getItemType())
                .eq(InventoryAlert::getItemId, inventory.getItemId())
                .eq(InventoryAlert::getWarehouseId, inventory.getWarehouseId())
                .eq(InventoryAlert::getIsHandled, 0)
                .eq(InventoryAlert::getDeleted, 0)
                .and(w -> w.eq(InventoryAlert::getBatchNo, inventory.getBatchNo())
                        .or().isNull(InventoryAlert::getBatchNo));
        return inventoryAlertMapper.selectCount(wrapper) > 0;
    }

    /** 该库存对应的物料+仓库+批次是否存在异常异动 */
    private boolean hasAnomalyMovement(Inventory inventory) {
        LambdaQueryWrapper<InventoryMovement> wrapper = new LambdaQueryWrapper<InventoryMovement>()
                .eq(InventoryMovement::getItemType, inventory.getItemType())
                .eq(InventoryMovement::getItemId, inventory.getItemId())
                .eq(InventoryMovement::getWarehouseId, inventory.getWarehouseId())
                .eq(InventoryMovement::getBatchNo, inventory.getBatchNo())
                .ne(InventoryMovement::getAnomalyType, Constants.ANOMALY_TYPE_NORMAL)
                .eq(InventoryMovement::getDeleted, 0);
        return inventoryMovementMapper.selectCount(wrapper) > 0;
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
