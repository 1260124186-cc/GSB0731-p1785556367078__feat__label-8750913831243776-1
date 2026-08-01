package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.service.InventoryTransactionService;
import com.rubber.inventory.vo.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final InventoryTransactionService inventoryTransactionService;
    private final MaterialEntryMapper materialEntryMapper;
    private final ProductOutboundMapper productOutboundMapper;
    private final SupplierMapper supplierMapper;
    private final CustomerMapper customerMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<InventoryVO> page(QueryDTO queryDTO) {
        Page<Inventory> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(Inventory::getItemType, queryDTO.getItemType());
        }
        if (queryDTO.getItemId() != null) {
            wrapper.eq(Inventory::getItemId, queryDTO.getItemId());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(Inventory::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Inventory::getBatchNo, queryDTO.getKeyword());
        }
        // 入库时间（库存记录的入库/生产日期）
        if (queryDTO.getStartDate() != null) {
            wrapper.ge(Inventory::getProductionDate, queryDTO.getStartDate());
        }
        if (queryDTO.getEndDate() != null) {
            wrapper.le(Inventory::getProductionDate, queryDTO.getEndDate());
        }
        // 有效状态：NORMAL-有效，EXPIRING-临期（30天内），EXPIRED-已过期
        if (StringUtils.hasText(queryDTO.getValidStatus())) {
            LocalDate today = LocalDate.now();
            switch (queryDTO.getValidStatus()) {
                case Constants.VALID_STATUS_NORMAL -> wrapper.and(w -> w.isNull(Inventory::getExpiryDate)
                        .or().gt(Inventory::getExpiryDate, today.plusDays(30)));
                case Constants.VALID_STATUS_EXPIRING -> wrapper.ge(Inventory::getExpiryDate, today)
                        .le(Inventory::getExpiryDate, today.plusDays(30));
                case Constants.VALID_STATUS_EXPIRED -> wrapper.lt(Inventory::getExpiryDate, today);
                default -> { }
            }
        }
        // 规格：模糊匹配原料/产品规格，按物料类型过滤物料ID集合
        if (StringUtils.hasText(queryDTO.getSpec())) {
            applySpecFilter(wrapper, queryDTO);
        }
        // 供应商：按原料入库单反查该供应商供过的（物料+批次）组合
        if (queryDTO.getSupplierId() != null) {
            applySupplierFilter(wrapper, queryDTO.getSupplierId());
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

    /**
     * 规格筛选：按原料/产品规格模糊匹配物料ID后回筛库存
     */
    private void applySpecFilter(LambdaQueryWrapper<Inventory> wrapper, QueryDTO queryDTO) {
        String spec = queryDTO.getSpec();
        boolean forMaterial = !StringUtils.hasText(queryDTO.getItemType())
                || Constants.ITEM_TYPE_MATERIAL.equals(queryDTO.getItemType());
        boolean forProduct = !StringUtils.hasText(queryDTO.getItemType())
                || Constants.ITEM_TYPE_PRODUCT.equals(queryDTO.getItemType());

        List<String> conditions = new java.util.ArrayList<>();
        if (forMaterial) {
            List<Long> materialIds = materialMapper.selectList(
                    new LambdaQueryWrapper<Material>()
                            .select(Material::getId)
                            .like(Material::getSpec, spec)
                            .eq(Material::getDeleted, 0)
            ).stream().map(Material::getId).collect(Collectors.toList());
            conditions.add(materialIds.isEmpty() ? "1=0"
                    : "(item_type = 'MATERIAL' AND item_id IN (" + joinIds(materialIds) + "))");
        }
        if (forProduct) {
            List<Long> productIds = productMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .select(Product::getId)
                            .like(Product::getSpec, spec)
                            .eq(Product::getDeleted, 0)
            ).stream().map(Product::getId).collect(Collectors.toList());
            conditions.add(productIds.isEmpty() ? "1=0"
                    : "(item_type = 'PRODUCT' AND item_id IN (" + joinIds(productIds) + "))");
        }
        wrapper.and(w -> w.apply("(" + String.join(" OR ", conditions) + ")"));
    }

    /**
     * 供应商筛选：按原料入库单反查（物料+批次）组合（仅对原料库存生效）
     */
    private void applySupplierFilter(LambdaQueryWrapper<Inventory> wrapper, Long supplierId) {
        List<MaterialEntry> entries = materialEntryMapper.selectList(
                new LambdaQueryWrapper<MaterialEntry>()
                        .select(MaterialEntry::getMaterialId, MaterialEntry::getBatchNo)
                        .eq(MaterialEntry::getSupplierId, supplierId)
                        .eq(MaterialEntry::getDeleted, 0)
                        .last("LIMIT 500")
        );
        if (entries.isEmpty()) {
            wrapper.and(w -> w.apply("1=0"));
            return;
        }
        wrapper.eq(Inventory::getItemType, Constants.ITEM_TYPE_MATERIAL);
        wrapper.and(outer -> {
            for (MaterialEntry entry : entries) {
                outer.or(inner -> inner.eq(Inventory::getItemId, entry.getMaterialId())
                        .eq(Inventory::getBatchNo, entry.getBatchNo()));
            }
        });
    }

    private String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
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
                shelfLifeDays, Constants.CHANGE_TYPE_IN, null, null, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                              String batchNo, BigDecimal quantity, BigDecimal unitPrice, Integer shelfLifeDays,
                              String changeType, String bizType, Long bizId, String bizNo, String remark) {
        // 查找现有库存记录
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);
        BigDecimal beforeQuantity = inventory != null ? inventory.getQuantity() : BigDecimal.ZERO;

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
            inventory.setBatchStatus(Constants.BATCH_STATUS_NORMAL);
            inventory.setQuantity(quantity);
            inventory.setAvgCost(unitPrice);
            inventory.setProductionDate(LocalDate.now());

            if (shelfLifeDays != null && shelfLifeDays > 0) {
                inventory.setExpiryDate(LocalDate.now().plusDays(shelfLifeDays));
            }

            this.save(inventory);
        }

        // 记录库存异动
        recordTransaction(itemType, itemId, warehouseId, storageLocation, batchNo,
                changeType, bizType, bizId, bizNo, quantity, beforeQuantity, inventory.getQuantity(), remark);

        // 实时检查库存超限预警（产品）
        checkItemAlertRealtime(itemType, itemId);

        log.debug("库存增加: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity) {
        decreaseStock(itemType, itemId, warehouseId, batchNo, quantity, null, null, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStock(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity,
                              String bizType, Long bizId, String bizNo, String remark) {
        // 先尝试精确匹配批次号
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);

        // 冻结批次禁止出库
        if (inventory != null && Constants.BATCH_STATUS_FROZEN.equals(inventory.getBatchStatus())) {
            throw new BusinessException("批次[" + batchNo + "]已冻结，禁止出库");
        }

        // 如果没有找到精确匹配的批次，尝试从该仓库该物料的任意批次扣减
        if (inventory == null || inventory.getQuantity().compareTo(quantity) < 0) {
            // 查找该仓库该物料的所有库存记录（排除冻结批次）
            List<Inventory> inventoryList = this.list(
                    new LambdaQueryWrapper<Inventory>()
                            .eq(Inventory::getItemType, itemType)
                            .eq(Inventory::getItemId, itemId)
                            .eq(Inventory::getWarehouseId, warehouseId)
                            .ne(Inventory::getBatchStatus, Constants.BATCH_STATUS_FROZEN)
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

            // 按FIFO原则扣减库存，逐批次记录异动
            BigDecimal remaining = quantity;
            for (Inventory inv : inventoryList) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

                BigDecimal available = inv.getQuantity();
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

                recordTransaction(itemType, itemId, warehouseId, inv.getStorageLocation(), inv.getBatchNo(),
                        Constants.CHANGE_TYPE_OUT, bizType, bizId, bizNo,
                        deducted, available, inv.getQuantity(), remark);
            }
        } else {
            // 精确匹配成功，直接扣减
            BigDecimal beforeQuantity = inventory.getQuantity();
            inventory.setQuantity(inventory.getQuantity().subtract(quantity));
            this.updateById(inventory);

            recordTransaction(itemType, itemId, warehouseId, inventory.getStorageLocation(), batchNo,
                    Constants.CHANGE_TYPE_OUT, bizType, bizId, bizNo,
                    quantity, beforeQuantity, inventory.getQuantity(), remark);
        }

        // 实时检查库存不足预警（原料）
        checkItemAlertRealtime(itemType, itemId);

        log.debug("库存减少: itemType={}, itemId={}, quantity={}", itemType, itemId, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decreaseStockStrict(String itemType, Long itemId, Long warehouseId, String batchNo, BigDecimal quantity,
                                    String bizType, Long bizId, String bizNo, String remark) {
        if (!StringUtils.hasText(batchNo)) {
            throw new BusinessException("出库批次不能为空，请选择要出库的批次");
        }

        // 仅精确匹配批次，不做跨批次扣减
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);

        if (inventory == null || inventory.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "批次[" + batchNo + "]在该仓库无库存记录，请确认批次号");
        }
        if (Constants.BATCH_STATUS_FROZEN.equals(inventory.getBatchStatus())) {
            throw new BusinessException("批次[" + batchNo + "]已冻结，禁止出库");
        }
        if (inventory.getQuantity().compareTo(quantity) < 0) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "批次[" + batchNo + "]库存不足，当前: " + inventory.getQuantity() + ", 需要: " + quantity);
        }

        BigDecimal beforeQuantity = inventory.getQuantity();
        inventory.setQuantity(inventory.getQuantity().subtract(quantity));
        this.updateById(inventory);

        recordTransaction(itemType, itemId, warehouseId, inventory.getStorageLocation(), batchNo,
                Constants.CHANGE_TYPE_OUT, bizType, bizId, bizNo,
                quantity, beforeQuantity, inventory.getQuantity(), remark);

        // 实时检查库存不足预警（原料）
        checkItemAlertRealtime(itemType, itemId);

        log.debug("库存严格批次扣减: itemType={}, itemId={}, batchNo={}, quantity={}", itemType, itemId, batchNo, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjustStock(String itemType, Long itemId, Long warehouseId, String storageLocation,
                            String batchNo, BigDecimal quantity, BigDecimal unitPrice, String direction, String remark) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("调整数量必须大于0");
        }
        String adjustRemark = StringUtils.hasText(remark) ? remark : "手动调整库存";

        // 增加方向：沿用入库逻辑，按 ADJUST 类型正数落账
        if (!Constants.CHANGE_TYPE_OUT.equals(direction)) {
            increaseStock(itemType, itemId, warehouseId, storageLocation, batchNo, quantity, unitPrice,
                    null, Constants.CHANGE_TYPE_ADJUST, Constants.BIZ_TYPE_MANUAL_ADJUST, null, null, adjustRemark);
            return;
        }

        // 减少方向：严格按所选批次扣减，批次不存在、已冻结或不足时直接拦截
        if (!StringUtils.hasText(batchNo)) {
            throw new BusinessException("减少库存必须选择要调整的批次");
        }
        Inventory inventory = baseMapper.selectByItemInfo(itemType, itemId, warehouseId, batchNo);
        if (inventory == null || inventory.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "批次[" + batchNo + "]在该仓库无库存记录，请确认批次号");
        }
        if (Constants.BATCH_STATUS_FROZEN.equals(inventory.getBatchStatus())) {
            throw new BusinessException("批次[" + batchNo + "]已冻结，禁止调整");
        }
        if (inventory.getQuantity().compareTo(quantity) < 0) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "批次[" + batchNo + "]库存不足，当前: " + inventory.getQuantity() + ", 需减少: " + quantity);
        }

        BigDecimal beforeQuantity = inventory.getQuantity();
        inventory.setQuantity(inventory.getQuantity().subtract(quantity));
        this.updateById(inventory);

        // 减少调整按 ADJUST 类型负数落账（正-增，负-减）
        recordTransaction(itemType, itemId, warehouseId, inventory.getStorageLocation(), batchNo,
                Constants.CHANGE_TYPE_ADJUST, Constants.BIZ_TYPE_MANUAL_ADJUST, null, null,
                quantity.negate(), beforeQuantity, inventory.getQuantity(), adjustRemark);

        // 实时检查库存不足预警（原料）
        checkItemAlertRealtime(itemType, itemId);

        log.info("库存调整（减少）: itemType={}, itemId={}, batchNo={}, quantity={}", itemType, itemId, batchNo, quantity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBatchStatus(Long inventoryId, String batchStatus) {
        if (!Constants.BATCH_STATUS_NORMAL.equals(batchStatus) && !Constants.BATCH_STATUS_FROZEN.equals(batchStatus)) {
            throw new BusinessException("无效的批次状态: " + batchStatus);
        }
        Inventory inventory = this.getById(inventoryId);
        if (inventory == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "库存记录不存在");
        }
        inventory.setBatchStatus(batchStatus);
        this.updateById(inventory);
        log.info("批次状态变更: batchNo={}, status={}", inventory.getBatchNo(), batchStatus);
    }

    @Override
    public BatchTraceVO getBatchTrace(String itemType, Long itemId, String batchNo) {
        BatchTraceVO vo = new BatchTraceVO();
        vo.setItemType(itemType);
        vo.setItemId(itemId);
        vo.setBatchNo(batchNo);

        // 物料信息
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            if (material == null) {
                throw new BusinessException(ResultCode.DATA_NOT_FOUND, "原料不存在");
            }
            vo.setItemCode(material.getMaterialCode());
            vo.setItemName(material.getMaterialName());
            vo.setUnit(material.getUnit());
        } else {
            Product product = productMapper.selectById(itemId);
            if (product == null) {
                throw new BusinessException(ResultCode.DATA_NOT_FOUND, "产品不存在");
            }
            vo.setItemCode(product.getProductCode());
            vo.setItemName(product.getProductName());
            vo.setUnit(product.getUnit());
        }

        // 批次库存分布（包含已出清的记录，便于看清批次去向）
        List<Inventory> inventories = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getItemType, itemType)
                        .eq(Inventory::getItemId, itemId)
                        .eq(Inventory::getBatchNo, batchNo)
                        .eq(Inventory::getDeleted, 0)
                        .orderByAsc(Inventory::getWarehouseId)
        );
        List<InventoryVO> inventoryVOs = inventories.stream().map(this::convertToVO).collect(Collectors.toList());
        vo.setInventories(inventoryVOs);
        vo.setTotalQuantity(inventories.stream().map(Inventory::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add));
        vo.setTotalValue(inventories.stream()
                .map(i -> i.getQuantity().multiply(i.getAvgCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 关联出入库单据
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            List<MaterialEntry> entries = materialEntryMapper.selectList(
                    new LambdaQueryWrapper<MaterialEntry>()
                            .eq(MaterialEntry::getMaterialId, itemId)
                            .eq(MaterialEntry::getBatchNo, batchNo)
                            .eq(MaterialEntry::getDeleted, 0)
                            .orderByAsc(MaterialEntry::getEntryDate)
            );
            vo.setEntries(entries.stream().map(this::convertEntryToVO).collect(Collectors.toList()));
        } else {
            List<ProductOutbound> outbounds = productOutboundMapper.selectList(
                    new LambdaQueryWrapper<ProductOutbound>()
                            .eq(ProductOutbound::getProductId, itemId)
                            .eq(ProductOutbound::getBatchNo, batchNo)
                            .eq(ProductOutbound::getDeleted, 0)
                            .orderByAsc(ProductOutbound::getOutboundDate)
            );
            vo.setOutbounds(outbounds.stream().map(this::convertOutboundToVO).collect(Collectors.toList()));
        }

        // 批次异动流水
        vo.setTransactions(inventoryTransactionService.listByBatch(itemType, itemId, batchNo));

        // 关联预警（仅当前批次，不混入同仓库的仓库级预警）
        List<InventoryAlert> alerts = inventoryAlertMapper.selectList(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getItemType, itemType)
                        .eq(InventoryAlert::getItemId, itemId)
                        .eq(InventoryAlert::getBatchNo, batchNo)
                        .eq(InventoryAlert::getDeleted, 0)
                        .orderByDesc(InventoryAlert::getAlertTime)
                        .last("LIMIT 20")
        );
        vo.setAlerts(alerts.stream().map(this::convertAlertToVO).collect(Collectors.toList()));
        vo.setHasUnhandledAlert(alerts.stream().anyMatch(a -> a.getIsHandled() != null && a.getIsHandled() == 0));

        return vo;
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
    public void checkInventoryAlerts() {
        checkInventoryAlerts(Constants.ALERT_SOURCE_SCHEDULED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkInventoryAlerts(String alertSource) {
        log.info("开始检查库存预警...来源: {}", alertSource);

        // 检查原料库存不足（按仓库分别检测）
        List<Material> materials = materialMapper.selectList(
                new LambdaQueryWrapper<Material>()
                        .eq(Material::getDeleted, 0)
                        .eq(Material::getStatus, 1)
                        .isNotNull(Material::getMinStock)
        );

        for (Material material : materials) {
            checkLowStockByWarehouse(material, alertSource);
        }

        // 检查产品库存超限（按仓库分别检测）
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getDeleted, 0)
                        .eq(Product::getStatus, 1)
                        .isNotNull(Product::getMaxStock)
        );

        for (Product product : products) {
            checkOverStockByWarehouse(product, alertSource);
        }

        // 检查即将过期的库存（按批次所在仓库生成）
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
            String alertLevel = daysToExpiry <= 7 ? Constants.ALERT_LEVEL_HIGH
                    : daysToExpiry <= 15 ? Constants.ALERT_LEVEL_MEDIUM : Constants.ALERT_LEVEL_LOW;
            createAlert(inventory.getId(), inventory.getItemType(), inventory.getItemId(),
                    inventory.getWarehouseId(), inventory.getBatchNo(),
                    Constants.ALERT_TYPE_EXPIRING, alertLevel, alertSource,
                    "批次[" + inventory.getBatchNo() + "]将于" + daysToExpiry + "天后过期（临期预警提前30天）",
                    inventory.getQuantity(), new BigDecimal(30),
                    "物料[" + itemName + "]批次[" + inventory.getBatchNo() + "]将在" + daysToExpiry + "天后过期");
        }

        log.info("库存预警检查完成");
    }

    /**
     * 出入库后实时检查单个物料的库存预警（失败不影响主流程，按仓库分别检测）
     */
    private void checkItemAlertRealtime(String itemType, Long itemId) {
        try {
            if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
                Material material = materialMapper.selectById(itemId);
                if (material != null && material.getMinStock() != null) {
                    checkLowStockByWarehouse(material, Constants.ALERT_SOURCE_REALTIME);
                }
            } else {
                Product product = productMapper.selectById(itemId);
                if (product != null && product.getMaxStock() != null) {
                    checkOverStockByWarehouse(product, Constants.ALERT_SOURCE_REALTIME);
                }
            }
        } catch (Exception e) {
            log.error("实时库存预警检查失败: itemType={}, itemId={}", itemType, itemId, e);
        }
    }

    /**
     * 原料低库存检测：按仓库汇总库存分别判定（含已清零的仓库），低于警戒线按缺口深度分级，接近警戒线（120%以内）出低级预警
     */
    private void checkLowStockByWarehouse(Material material, String alertSource) {
        Map<Long, BigDecimal> stockByWarehouse = getStockByWarehouse(Constants.ITEM_TYPE_MATERIAL, material.getId());
        // 物料从未在任何仓库入过库时无法归属到具体仓库，不生成预警
        for (Map.Entry<Long, BigDecimal> entry : stockByWarehouse.entrySet()) {
            checkLowStockAlert(material, entry.getKey(), entry.getValue(), alertSource);
        }
    }

    /**
     * 产品库存超限检测：按仓库汇总库存分别判定，超过限额按超出幅度分级，接近限额（90%以上）出低级预警
     */
    private void checkOverStockByWarehouse(Product product, String alertSource) {
        Map<Long, BigDecimal> stockByWarehouse = getStockByWarehouse(Constants.ITEM_TYPE_PRODUCT, product.getId());
        for (Map.Entry<Long, BigDecimal> entry : stockByWarehouse.entrySet()) {
            checkOverStockAlert(product, entry.getKey(), entry.getValue(), alertSource);
        }
    }

    /**
     * 查询某物料在各仓库的库存量（按仓库分组，包含已清零的库存记录，保证清零场景也能归属到具体仓库）
     */
    private Map<Long, BigDecimal> getStockByWarehouse(String itemType, Long itemId) {
        List<Inventory> list = this.list(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getItemType, itemType)
                        .eq(Inventory::getItemId, itemId)
                        .eq(Inventory::getDeleted, 0)
        );
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Inventory inv : list) {
            result.merge(inv.getWarehouseId(), inv.getQuantity(), BigDecimal::add);
        }
        return result;
    }

    /**
     * 原料低库存判定（单仓库，warehouseId 为空表示物料级）
     */
    private void checkLowStockAlert(Material material, Long warehouseId, BigDecimal currentStock, String alertSource) {
        BigDecimal minStock = material.getMinStock();
        String warehouseName = warehouseId != null ? getWarehouseName(warehouseId) : null;
        String scope = warehouseName != null ? "仓库[" + warehouseName + "]" : "";
        String alertLevel;
        String triggerCondition;
        String message;
        if (currentStock.compareTo(minStock) < 0) {
            if (currentStock.compareTo(minStock.multiply(new BigDecimal("0.5"))) < 0) {
                alertLevel = Constants.ALERT_LEVEL_HIGH;
            } else if (currentStock.compareTo(minStock.multiply(new BigDecimal("0.8"))) < 0) {
                alertLevel = Constants.ALERT_LEVEL_MEDIUM;
            } else {
                alertLevel = Constants.ALERT_LEVEL_LOW;
            }
            triggerCondition = scope + "当前库存 " + currentStock + " 低于最低库存警戒线 " + minStock;
            message = "原料[" + material.getMaterialName() + "]" + scope + "库存不足，当前: " + currentStock + "，警戒线: " + minStock;
        } else if (currentStock.compareTo(minStock.multiply(new BigDecimal("1.2"))) < 0) {
            alertLevel = Constants.ALERT_LEVEL_LOW;
            triggerCondition = scope + "当前库存 " + currentStock + " 接近最低库存警戒线 " + minStock + "（高于警戒线不足20%）";
            message = "原料[" + material.getMaterialName() + "]" + scope + "库存接近警戒线，当前: " + currentStock + "，警戒线: " + minStock;
        } else {
            return;
        }
        createAlert(null, Constants.ITEM_TYPE_MATERIAL, material.getId(), warehouseId, null,
                Constants.ALERT_TYPE_LOW_STOCK, alertLevel, alertSource,
                triggerCondition, currentStock, minStock, message);
    }

    /**
     * 产品库存超限判定（单仓库）
     */
    private void checkOverStockAlert(Product product, Long warehouseId, BigDecimal currentStock, String alertSource) {
        BigDecimal maxStock = product.getMaxStock();
        String warehouseName = warehouseId != null ? getWarehouseName(warehouseId) : null;
        String scope = warehouseName != null ? "仓库[" + warehouseName + "]" : "";
        String alertLevel;
        String triggerCondition;
        String message;
        if (currentStock.compareTo(maxStock) > 0) {
            if (currentStock.compareTo(maxStock.multiply(new BigDecimal("1.2"))) > 0) {
                alertLevel = Constants.ALERT_LEVEL_HIGH;
            } else if (currentStock.compareTo(maxStock.multiply(new BigDecimal("1.1"))) > 0) {
                alertLevel = Constants.ALERT_LEVEL_MEDIUM;
            } else {
                alertLevel = Constants.ALERT_LEVEL_LOW;
            }
            triggerCondition = scope + "当前库存 " + currentStock + " 超过最高库存限额 " + maxStock;
            message = "产品[" + product.getProductName() + "]" + scope + "库存超限，当前: " + currentStock + "，上限: " + maxStock;
        } else if (currentStock.compareTo(maxStock.multiply(new BigDecimal("0.9"))) > 0) {
            alertLevel = Constants.ALERT_LEVEL_LOW;
            triggerCondition = scope + "当前库存 " + currentStock + " 接近最高库存限额 " + maxStock + "（已达限额90%以上）";
            message = "产品[" + product.getProductName() + "]" + scope + "库存接近限额，当前: " + currentStock + "，上限: " + maxStock;
        } else {
            return;
        }
        createAlert(null, Constants.ITEM_TYPE_PRODUCT, product.getId(), warehouseId, null,
                Constants.ALERT_TYPE_OVER_STOCK, alertLevel, alertSource,
                triggerCondition, currentStock, maxStock, message);
    }

    private String getWarehouseName(Long warehouseId) {
        Warehouse warehouse = warehouseMapper.selectById(warehouseId);
        return warehouse != null ? warehouse.getWarehouseName() : "未知仓库";
    }

    private void createAlert(Long inventoryId, String itemType, Long itemId, Long warehouseId, String batchNo,
                             String alertType, String alertLevel, String alertSource, String triggerCondition,
                             BigDecimal currentQuantity, BigDecimal thresholdValue, String message) {
        // 检查是否已存在相同的未处理预警（同物料、同类型、同仓库、同批次）
        LambdaQueryWrapper<InventoryAlert> dedupWrapper = new LambdaQueryWrapper<InventoryAlert>()
                .eq(InventoryAlert::getItemType, itemType)
                .eq(InventoryAlert::getItemId, itemId)
                .eq(InventoryAlert::getAlertType, alertType)
                .eq(InventoryAlert::getIsHandled, 0)
                .eq(InventoryAlert::getDeleted, 0)
                .eq(warehouseId != null, InventoryAlert::getWarehouseId, warehouseId)
                .isNull(warehouseId == null, InventoryAlert::getWarehouseId)
                .eq(StringUtils.hasText(batchNo), InventoryAlert::getBatchNo, batchNo)
                .isNull(!StringUtils.hasText(batchNo), InventoryAlert::getBatchNo);

        long count = inventoryAlertMapper.selectCount(dedupWrapper);

        if (count == 0) {
            InventoryAlert alert = new InventoryAlert();
            alert.setInventoryId(inventoryId);
            alert.setItemType(itemType);
            alert.setItemId(itemId);
            alert.setWarehouseId(warehouseId);
            alert.setBatchNo(batchNo);
            alert.setAlertType(alertType);
            alert.setAlertLevel(alertLevel);
            alert.setAlertSource(alertSource);
            alert.setTriggerCondition(triggerCondition);
            alert.setCurrentQuantity(currentQuantity);
            alert.setThresholdValue(thresholdValue);
            alert.setAlertMessage(message);
            alert.setIsHandled(0);
            alert.setAlertTime(LocalDateTime.now());
            inventoryAlertMapper.insert(alert);

            log.warn("创建库存预警: [{}] {}", alertLevel, message);
        }
    }

    /**
     * 记录库存异动（bizType 为空时不记录，兼容无业务上下文的调用）
     */
    private void recordTransaction(String itemType, Long itemId, Long warehouseId, String storageLocation,
                                   String batchNo, String changeType, String bizType, Long bizId, String bizNo,
                                   BigDecimal changeQuantity, BigDecimal beforeQuantity, BigDecimal afterQuantity,
                                   String remark) {
        if (!StringUtils.hasText(bizType)) {
            return;
        }
        InventoryTransaction tx = new InventoryTransaction();
        tx.setItemType(itemType);
        tx.setItemId(itemId);
        tx.setWarehouseId(warehouseId);
        tx.setStorageLocation(storageLocation);
        tx.setBatchNo(batchNo);
        tx.setChangeType(changeType);
        tx.setBizType(bizType);
        tx.setBizId(bizId);
        tx.setBizNo(bizNo);
        tx.setChangeQuantity(changeQuantity);
        tx.setBeforeQuantity(beforeQuantity);
        tx.setAfterQuantity(afterQuantity);
        tx.setUnit(getItemUnit(itemType, itemId));
        tx.setOperatorId(getCurrentUserId());
        tx.setRemark(remark);
        tx.setTransTime(LocalDateTime.now());
        inventoryTransactionService.record(tx);
    }

    private String getItemUnit(String itemType, Long itemId) {
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            return material != null ? material.getUnit() : null;
        }
        Product product = productMapper.selectById(itemId);
        return product != null ? product.getUnit() : null;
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
                vo.setSpec(material.getSpec());
                vo.setUnit(material.getUnit());
            }
        } else {
            Product product = productMapper.selectById(inventory.getItemId());
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
                vo.setSpec(product.getSpec());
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

    private MaterialEntryVO convertEntryToVO(MaterialEntry entry) {
        MaterialEntryVO vo = new MaterialEntryVO();
        BeanUtils.copyProperties(entry, vo);
        Material material = materialMapper.selectById(entry.getMaterialId());
        if (material != null) {
            vo.setMaterialCode(material.getMaterialCode());
            vo.setMaterialName(material.getMaterialName());
        }
        Supplier supplier = supplierMapper.selectById(entry.getSupplierId());
        if (supplier != null) {
            vo.setSupplierName(supplier.getSupplierName());
        }
        Warehouse warehouse = warehouseMapper.selectById(entry.getWarehouseId());
        if (warehouse != null) {
            vo.setWarehouseName(warehouse.getWarehouseName());
        }
        return vo;
    }

    private ProductOutboundVO convertOutboundToVO(ProductOutbound outbound) {
        ProductOutboundVO vo = new ProductOutboundVO();
        BeanUtils.copyProperties(outbound, vo);
        Product product = productMapper.selectById(outbound.getProductId());
        if (product != null) {
            vo.setProductCode(product.getProductCode());
            vo.setProductName(product.getProductName());
        }
        Customer customer = customerMapper.selectById(outbound.getCustomerId());
        if (customer != null) {
            vo.setCustomerName(customer.getCustomerName());
        }
        Warehouse warehouse = warehouseMapper.selectById(outbound.getWarehouseId());
        if (warehouse != null) {
            vo.setWarehouseName(warehouse.getWarehouseName());
        }
        return vo;
    }

    private InventoryAlertVO convertAlertToVO(InventoryAlert alert) {
        InventoryAlertVO vo = new InventoryAlertVO();
        BeanUtils.copyProperties(alert, vo);
        if (Constants.ITEM_TYPE_MATERIAL.equals(alert.getItemType())) {
            Material material = materialMapper.selectById(alert.getItemId());
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
            }
        } else {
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
            User handler = userMapper.selectById(alert.getHandlerId());
            if (handler != null) {
                vo.setHandlerName(handler.getRealName() != null ? handler.getRealName() : handler.getUsername());
            }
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

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            return ((SecurityUser) authentication.getPrincipal()).getId();
        }
        return null;
    }
}
