package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.vo.AlertVO;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.BatchVO;
import com.rubber.inventory.vo.InventoryMovementVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 批次Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BatchServiceImpl extends ServiceImpl<BatchMapper, Batch> implements BatchService {

    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final SupplierMapper supplierMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryAlertMapper inventoryAlertMapper;
    private final InventoryMovementService inventoryMovementService;

    @Override
    public PageResult<BatchVO> page(QueryDTO queryDTO) {
        Page<Batch> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<Batch> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(Batch::getBatchNo, queryDTO.getKeyword())
                    .or().like(Batch::getItemName, queryDTO.getKeyword())
                    .or().like(Batch::getItemCode, queryDTO.getKeyword()));
        }
        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(Batch::getItemType, queryDTO.getItemType());
        }
        if (queryDTO.getItemId() != null) {
            wrapper.eq(Batch::getItemId, queryDTO.getItemId());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(Batch::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (StringUtils.hasText(queryDTO.getBatchStatus())) {
            wrapper.eq(Batch::getBatchStatus, queryDTO.getBatchStatus());
        }
        if (queryDTO.getSupplierId() != null) {
            wrapper.eq(Batch::getSupplierId, queryDTO.getSupplierId());
        }
        if (queryDTO.getStartDate() != null) {
            wrapper.ge(Batch::getFirstInTime, queryDTO.getStartDate().atStartOfDay());
        }
        if (queryDTO.getEndDate() != null) {
            wrapper.le(Batch::getFirstInTime, queryDTO.getEndDate().atTime(23, 59, 59));
        }

        wrapper.eq(Batch::getDeleted, 0).orderByDesc(Batch::getFirstInTime);

        Page<Batch> result = this.page(page, wrapper);
        List<BatchVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public BatchVO getDetail(Long id) {
        Batch batch = this.getById(id);
        return batch != null ? convertToVO(batch) : null;
    }

    @Override
    public List<BatchVO> listByItem(String itemType, Long itemId, Long warehouseId, String batchStatus, Long supplierId) {
        return baseMapper.selectBatchDistribution(itemType, itemId, warehouseId, batchStatus, supplierId)
                .stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public BatchTraceVO getTrace(String batchNo, String itemType, Long itemId) {
        Batch batch = baseMapper.selectByBatchInfo(batchNo, itemType, itemId);
        BatchTraceVO trace = new BatchTraceVO();
        if (batch != null) {
            trace.setBatch(convertToVO(batch));
        }

        List<InventoryMovementVO> allMovements = inventoryMovementService.listByBatch(batchNo, itemType, itemId);
        trace.setTimeline(allMovements);
        trace.setInboundRecords(allMovements.stream()
                .filter(m -> Constants.DIRECTION_IN.equals(m.getDirection()))
                .collect(Collectors.toList()));
        trace.setOutboundRecords(allMovements.stream()
                .filter(m -> Constants.DIRECTION_OUT.equals(m.getDirection()))
                .collect(Collectors.toList()));
        trace.setAdjustRecords(allMovements.stream()
                .filter(m -> Constants.MOVEMENT_BIZ_ADJUST.equals(m.getBizType())
                        || Constants.MOVEMENT_BIZ_CHECK.equals(m.getBizType()))
                .collect(Collectors.toList()));

        BigDecimal totalIn = allMovements.stream()
                .filter(m -> Constants.DIRECTION_IN.equals(m.getDirection()))
                .map(InventoryMovementVO::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOut = allMovements.stream()
                .filter(m -> Constants.DIRECTION_OUT.equals(m.getDirection()))
                .map(InventoryMovementVO::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        trace.setTotalIn(totalIn);
        trace.setTotalOut(totalOut);
        trace.setCurrentBalance(totalIn.subtract(totalOut));

        // 相关预警
        List<InventoryAlert> alerts = inventoryAlertMapper.selectList(
                new LambdaQueryWrapper<InventoryAlert>()
                        .eq(InventoryAlert::getBatchNo, batchNo)
                        .eq(InventoryAlert::getItemType, itemType)
                        .eq(InventoryAlert::getItemId, itemId)
                        .eq(InventoryAlert::getDeleted, 0)
                        .orderByDesc(InventoryAlert::getAlertTime));
        trace.setAlerts(alerts.stream().map(this::convertAlertToVO).collect(Collectors.toList()));

        // 当前库存分布
        List<Inventory> inventories = inventoryMapper.selectList(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getBatchNo, batchNo)
                        .eq(Inventory::getItemType, itemType)
                        .eq(Inventory::getItemId, itemId)
                        .eq(Inventory::getDeleted, 0)
                        .gt(Inventory::getQuantity, BigDecimal.ZERO));
        trace.setInventoryDistribution(inventories.stream().map(inv -> {
            com.rubber.inventory.vo.InventoryVO vo = new com.rubber.inventory.vo.InventoryVO();
            BeanUtils.copyProperties(inv, vo);
            if (inv.getWarehouseId() != null) {
                Warehouse w = warehouseMapper.selectById(inv.getWarehouseId());
                if (w != null) vo.setWarehouseName(w.getWarehouseName());
            }
            vo.setTotalValue(inv.getQuantity().multiply(inv.getAvgCost()));
            return vo;
        }).collect(Collectors.toList()));

        return trace;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Batch registerInbound(String itemType, Long itemId, String batchNo, Long warehouseId,
                                 String storageLocation, BigDecimal quantity, BigDecimal unitPrice,
                                 Long supplierId, Integer shelfLifeDays, Long sourceEntryId,
                                 String sourceEntryNo, LocalDate productionDate, LocalDate expiryDate,
                                 String remark) {
        Batch batch = baseMapper.selectByBatchInfo(batchNo, itemType, itemId);
        LocalDateTime now = LocalDateTime.now();
        if (batch == null) {
            batch = new Batch();
            batch.setBatchNo(batchNo);
            batch.setItemType(itemType);
            batch.setItemId(itemId);
            batch.setWarehouseId(warehouseId);
            batch.setStorageLocation(storageLocation);
            batch.setTotalInQuantity(BigDecimal.ZERO);
            batch.setTotalOutQuantity(BigDecimal.ZERO);
            batch.setCurrentQuantity(BigDecimal.ZERO);
            batch.setAvgCost(unitPrice);
            batch.setSourceEntryId(sourceEntryId);
            batch.setSourceEntryNo(sourceEntryNo);
            batch.setFirstInTime(now);
            batch.setBatchStatus(Constants.BATCH_STATUS_NORMAL);
            batch.setRemark(remark);
            fillItemInfo(batch, itemType, itemId, supplierId, shelfLifeDays, productionDate, expiryDate);
        }

        // 加权平均成本
        BigDecimal oldValue = batch.getCurrentQuantity().multiply(batch.getAvgCost() == null ? BigDecimal.ZERO : batch.getAvgCost());
        BigDecimal newValue = quantity.multiply(unitPrice == null ? BigDecimal.ZERO : unitPrice);
        BigDecimal newQty = batch.getCurrentQuantity().add(quantity);
        if (newQty.compareTo(BigDecimal.ZERO) > 0) {
            batch.setAvgCost(oldValue.add(newValue).divide(newQty, 4, java.math.RoundingMode.HALF_UP));
        }
        batch.setTotalInQuantity(batch.getTotalInQuantity().add(quantity));
        batch.setCurrentQuantity(newQty);
        batch.setLastMovementTime(now);
        if (batch.getFirstInTime() == null) {
            batch.setFirstInTime(now);
        }
        refreshBatchStatus(batch);
        if (batch.getId() == null) {
            this.save(batch);
        } else {
            this.updateById(batch);
        }
        return batch;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerOutbound(String itemType, Long itemId, String batchNo, BigDecimal quantity) {
        Batch batch = baseMapper.selectByBatchInfo(batchNo, itemType, itemId);
        if (batch == null) {
            log.warn("出库更新批次档案时未找到批次: batchNo={}, item={}", batchNo, itemId);
            return;
        }
        batch.setTotalOutQuantity(batch.getTotalOutQuantity().add(quantity));
        batch.setCurrentQuantity(batch.getCurrentQuantity().subtract(quantity).max(BigDecimal.ZERO));
        batch.setLastMovementTime(LocalDateTime.now());
        refreshBatchStatus(batch);
        this.updateById(batch);
    }

    @Override
    public void refreshBatchStatus(Batch batch) {
        if (Constants.BATCH_STATUS_FROZEN.equals(batch.getBatchStatus())) {
            return;
        }
        if (batch.getCurrentQuantity() == null
                || batch.getCurrentQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            batch.setBatchStatus(Constants.BATCH_STATUS_CONSUMED);
            return;
        }
        if (batch.getExpiryDate() != null
                && !batch.getExpiryDate().isAfter(LocalDate.now())) {
            batch.setBatchStatus(Constants.BATCH_STATUS_EXPIRED);
            return;
        }
        batch.setBatchStatus(Constants.BATCH_STATUS_NORMAL);
    }

    @Override
    public void updateStatus(Long id, String batchStatus) {
        Batch batch = this.getById(id);
        if (batch != null) {
            batch.setBatchStatus(batchStatus);
            this.updateById(batch);
        }
    }

    private void fillItemInfo(Batch batch, String itemType, Long itemId, Long supplierId,
                              Integer shelfLifeDays, LocalDate productionDate, LocalDate expiryDate) {
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            if (material != null) {
                batch.setItemCode(material.getMaterialCode());
                batch.setItemName(material.getMaterialName());
                batch.setSpecification(material.getSpec());
            }
        } else {
            Product product = productMapper.selectById(itemId);
            if (product != null) {
                batch.setItemCode(product.getProductCode());
                batch.setItemName(product.getProductName());
                batch.setSpecification(product.getSpec());
            }
        }
        if (supplierId != null) {
            batch.setSupplierId(supplierId);
            Supplier supplier = supplierMapper.selectById(supplierId);
            if (supplier != null) {
                batch.setSupplierName(supplier.getSupplierName());
            }
        }
        batch.setShelfLifeDays(shelfLifeDays);
        batch.setProductionDate(productionDate);
        batch.setExpiryDate(expiryDate);
        if (expiryDate == null && productionDate != null && shelfLifeDays != null && shelfLifeDays > 0) {
            batch.setExpiryDate(productionDate.plusDays(shelfLifeDays));
        }
    }

    private BatchVO convertToVO(Batch batch) {
        BatchVO vo = new BatchVO();
        BeanUtils.copyProperties(batch, vo);
        if (batch.getWarehouseId() != null) {
            Warehouse w = warehouseMapper.selectById(batch.getWarehouseId());
            if (w != null) vo.setWarehouseName(w.getWarehouseName());
        }
        if (batch.getExpiryDate() != null) {
            vo.setDaysToExpiry((int) ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiryDate()));
        }
        return vo;
    }

    private AlertVO convertAlertToVO(InventoryAlert alert) {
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
        } else {
            Product p = productMapper.selectById(alert.getItemId());
            if (p != null) {
                vo.setItemCode(p.getProductCode());
                vo.setItemName(p.getProductName());
            }
        }
        return vo;
    }
}
