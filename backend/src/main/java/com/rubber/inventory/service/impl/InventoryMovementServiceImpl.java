package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.MovementContext;
import com.rubber.inventory.dto.MovementQueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.InventoryMovementVO;
import com.rubber.inventory.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 库存异动流水Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryMovementServiceImpl extends ServiceImpl<InventoryMovementMapper, InventoryMovement>
        implements InventoryMovementService {

    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final SupplierMapper supplierMapper;
    private final MaterialEntryMapper materialEntryMapper;
    private final UserMapper userMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryAlertMapper inventoryAlertMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /** 异动分析缓存 key 前缀 */
    private static final String ANALYZE_CACHE_PREFIX = "inventory:movement:analyze:";
    /** 重复操作判定窗口（分钟） */
    private static final long DUPLICATE_WINDOW_MINUTES = 5;
    /** 异常波动倍数阈值 */
    private static final BigDecimal FLUCTUATION_MULTIPLIER = new BigDecimal("5");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordMovement(String itemType, Long itemId, Long warehouseId, String storageLocation, String batchNo,
                               String direction, BigDecimal quantity, BigDecimal beforeQty, BigDecimal afterQty,
                               BigDecimal unitPrice, MovementContext context) {
        InventoryMovement movement = new InventoryMovement();
        movement.setMovementNo(generateMovementNo());
        movement.setItemType(itemType);
        movement.setItemId(itemId);
        movement.setWarehouseId(warehouseId);
        movement.setStorageLocation(storageLocation);
        movement.setBatchNo(batchNo);
        movement.setMovementType(context != null && context.getMovementType() != null
                ? context.getMovementType() : Constants.MOVEMENT_TYPE_ADJUST);
        movement.setDirection(direction);
        movement.setQuantity(quantity != null ? quantity.abs() : BigDecimal.ZERO);
        movement.setBeforeQuantity(beforeQty);
        movement.setAfterQuantity(afterQty);
        movement.setUnitPrice(unitPrice);
        movement.setMovementTime(LocalDateTime.now());
        if (context != null) {
            movement.setSourceType(context.getSourceType());
            movement.setSourceId(context.getSourceId());
            movement.setSourceNo(context.getSourceNo());
            movement.setOperatorId(context.getOperatorId());
            movement.setRemark(context.getRemark());
        }
        // 异常识别
        movement.setAnomalyType(detectAnomaly(itemType, itemId, warehouseId, direction, movement.getQuantity()));

        this.save(movement);
        // 清除异动分析缓存，保证一致性
        evictAnalyzeCache();
        log.debug("记录库存异动: no={}, type={}, direction={}, qty={}, anomaly={}",
                movement.getMovementNo(), movement.getMovementType(), direction, movement.getQuantity(), movement.getAnomalyType());
    }

    /**
     * 异常识别：短时间内同物料同仓库同量同方向 → 重复操作；单笔远超历史均值 → 异常波动
     */
    private String detectAnomaly(String itemType, Long itemId, Long warehouseId, String direction, BigDecimal quantity) {
        // 重复操作：近 N 分钟内存在相同 item+warehouse+direction+quantity 的流水
        long duplicateCount = this.count(new LambdaQueryWrapper<InventoryMovement>()
                .eq(InventoryMovement::getItemType, itemType)
                .eq(InventoryMovement::getItemId, itemId)
                .eq(InventoryMovement::getWarehouseId, warehouseId)
                .eq(InventoryMovement::getDirection, direction)
                .eq(InventoryMovement::getQuantity, quantity)
                .eq(InventoryMovement::getDeleted, 0)
                .ge(InventoryMovement::getMovementTime, LocalDateTime.now().minusMinutes(DUPLICATE_WINDOW_MINUTES)));
        if (duplicateCount > 0) {
            return Constants.ANOMALY_TYPE_DUPLICATE_OP;
        }
        // 异常波动：当前数量超过历史同物料同方向均值的 N 倍
        List<InventoryMovement> history = this.list(new LambdaQueryWrapper<InventoryMovement>()
                .eq(InventoryMovement::getItemType, itemType)
                .eq(InventoryMovement::getItemId, itemId)
                .eq(InventoryMovement::getDirection, direction)
                .eq(InventoryMovement::getDeleted, 0));
        if (history.size() >= 3) {
            BigDecimal sum = history.stream().map(InventoryMovement::getQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avg = sum.divide(new BigDecimal(history.size()), 2, RoundingMode.HALF_UP);
            if (avg.compareTo(BigDecimal.ZERO) > 0
                    && quantity.compareTo(avg.multiply(FLUCTUATION_MULTIPLIER)) > 0) {
                return Constants.ANOMALY_TYPE_ABNORMAL_FLUCTUATION;
            }
        }
        return Constants.ANOMALY_TYPE_NORMAL;
    }

    private String generateMovementNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = Constants.MOVEMENT_NO_PREFIX + dateStr;
        long count = this.count(new LambdaQueryWrapper<InventoryMovement>().likeRight(InventoryMovement::getMovementNo, prefix));
        return prefix + String.format("%05d", count + 1);
    }

    @Override
    public PageResult<InventoryMovementVO> page(MovementQueryDTO queryDTO) {
        Page<InventoryMovement> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        Page<InventoryMovement> result = this.page(page, buildWrapper(queryDTO));
        List<InventoryMovementVO> voList = result.getRecords().stream()
                .map(this::convertToVO).collect(Collectors.toList());
        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public List<InventoryMovementVO> list(MovementQueryDTO queryDTO) {
        return this.list(buildWrapper(queryDTO)).stream()
                .map(this::convertToVO).collect(Collectors.toList());
    }

    private LambdaQueryWrapper<InventoryMovement> buildWrapper(MovementQueryDTO q) {
        LambdaQueryWrapper<InventoryMovement> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(q.getItemType())) {
            wrapper.eq(InventoryMovement::getItemType, q.getItemType());
        }
        if (q.getItemId() != null) {
            wrapper.eq(InventoryMovement::getItemId, q.getItemId());
        }
        if (q.getWarehouseId() != null) {
            wrapper.eq(InventoryMovement::getWarehouseId, q.getWarehouseId());
        }
        if (StringUtils.hasText(q.getBatchNo())) {
            wrapper.eq(InventoryMovement::getBatchNo, q.getBatchNo());
        }
        if (StringUtils.hasText(q.getMovementType())) {
            wrapper.eq(InventoryMovement::getMovementType, q.getMovementType());
        }
        if (StringUtils.hasText(q.getAnomalyType())) {
            wrapper.eq(InventoryMovement::getAnomalyType, q.getAnomalyType());
        }
        if (q.getOperatorId() != null) {
            wrapper.eq(InventoryMovement::getOperatorId, q.getOperatorId());
        }
        if (StringUtils.hasText(q.getKeyword())) {
            wrapper.and(w -> w.like(InventoryMovement::getMovementNo, q.getKeyword())
                    .or().like(InventoryMovement::getBatchNo, q.getKeyword())
                    .or().like(InventoryMovement::getSourceNo, q.getKeyword()));
        }
        if (q.getStartDate() != null) {
            wrapper.ge(InventoryMovement::getMovementTime, q.getStartDate().atStartOfDay());
        }
        if (q.getEndDate() != null) {
            wrapper.le(InventoryMovement::getMovementTime, q.getEndDate().atTime(23, 59, 59));
        }
        wrapper.eq(InventoryMovement::getDeleted, 0).orderByDesc(InventoryMovement::getMovementTime);
        return wrapper;
    }

    @Override
    public BatchTraceVO getBatchTrace(String itemType, Long itemId, String batchNo, Long warehouseId, String storageLocation) {
        BatchTraceVO vo = new BatchTraceVO();
        vo.setBatchNo(batchNo);
        vo.setItemType(itemType);
        vo.setItemId(itemId);

        // 物料/产品基础信息
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            Material material = materialMapper.selectById(itemId);
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
                vo.setSpec(material.getSpec());
                vo.setUnit(material.getUnit());
            }
        } else {
            Product product = productMapper.selectById(itemId);
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
                vo.setSpec(product.getSpec());
                vo.setUnit(product.getUnit());
            }
        }

        // 首次入库信息（供应商、入库时间）——原料批次
        if (Constants.ITEM_TYPE_MATERIAL.equals(itemType)) {
            MaterialEntry firstEntry = materialEntryMapper.selectOne(new LambdaQueryWrapper<MaterialEntry>()
                    .eq(MaterialEntry::getMaterialId, itemId)
                    .eq(MaterialEntry::getBatchNo, batchNo)
                    .eq(MaterialEntry::getDeleted, 0)
                    .orderByAsc(MaterialEntry::getEntryDate)
                    .last("LIMIT 1"));
            if (firstEntry != null) {
                vo.setFirstEntryDate(firstEntry.getEntryDate());
                Supplier supplier = supplierMapper.selectById(firstEntry.getSupplierId());
                if (supplier != null) {
                    vo.setSupplierName(supplier.getSupplierName());
                }
            }
        }

        // 异动链路（按时间升序，可按仓库/仓位收窄）
        LambdaQueryWrapper<InventoryMovement> mvWrapper = new LambdaQueryWrapper<InventoryMovement>()
                .eq(InventoryMovement::getItemType, itemType)
                .eq(InventoryMovement::getItemId, itemId)
                .eq(InventoryMovement::getBatchNo, batchNo)
                .eq(InventoryMovement::getDeleted, 0);
        if (warehouseId != null) {
            mvWrapper.eq(InventoryMovement::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(storageLocation)) {
            mvWrapper.eq(InventoryMovement::getStorageLocation, storageLocation);
        }
        mvWrapper.orderByAsc(InventoryMovement::getMovementTime);
        List<InventoryMovement> movements = this.list(mvWrapper);
        vo.setMovements(movements.stream().map(this::convertToVO).collect(Collectors.toList()));

        BigDecimal totalIn = movements.stream()
                .filter(m -> Constants.MOVEMENT_DIRECTION_IN.equals(m.getDirection()))
                .map(InventoryMovement::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOut = movements.stream()
                .filter(m -> Constants.MOVEMENT_DIRECTION_OUT.equals(m.getDirection()))
                .map(InventoryMovement::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setTotalInQuantity(totalIn);
        vo.setTotalOutQuantity(totalOut);
        vo.setHasAnomaly(movements.stream()
                .anyMatch(m -> m.getAnomalyType() != null && !Constants.ANOMALY_TYPE_NORMAL.equals(m.getAnomalyType())));
        // 该批次是否存在未处理预警（按 物料+批次，含仓库级预警；指定仓库时收窄）
        LambdaQueryWrapper<InventoryAlert> alertWrapper = new LambdaQueryWrapper<InventoryAlert>()
                .eq(InventoryAlert::getItemType, itemType)
                .eq(InventoryAlert::getItemId, itemId)
                .eq(InventoryAlert::getIsHandled, 0)
                .eq(InventoryAlert::getDeleted, 0)
                .and(w -> w.eq(InventoryAlert::getBatchNo, batchNo).or().isNull(InventoryAlert::getBatchNo));
        if (warehouseId != null) {
            alertWrapper.eq(InventoryAlert::getWarehouseId, warehouseId);
        }
        long alertCount = inventoryAlertMapper.selectCount(alertWrapper);
        vo.setHasAlert(alertCount > 0);

        // 当前库存分布（可按仓库/仓位收窄）
        LambdaQueryWrapper<Inventory> invWrapper = new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getItemType, itemType)
                .eq(Inventory::getItemId, itemId)
                .eq(Inventory::getBatchNo, batchNo)
                .eq(Inventory::getDeleted, 0);
        if (warehouseId != null) {
            invWrapper.eq(Inventory::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(storageLocation)) {
            invWrapper.eq(Inventory::getStorageLocation, storageLocation);
        }
        List<Inventory> inventories = inventoryMapper.selectList(invWrapper);
        BigDecimal currentQty = inventories.stream().map(Inventory::getQuantity)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setCurrentQuantity(currentQty);
        vo.setDistribution(inventories.stream().map(this::convertInventoryToVO).collect(Collectors.toList()));

        // 生产/过期/批次状态（取第一条库存记录的日期）
        LocalDate expiryDate = inventories.stream().map(Inventory::getExpiryDate)
                .filter(Objects::nonNull).findFirst().orElse(null);
        LocalDate productionDate = inventories.stream().map(Inventory::getProductionDate)
                .filter(Objects::nonNull).findFirst().orElse(null);
        vo.setExpiryDate(expiryDate);
        vo.setProductionDate(productionDate);
        vo.setBatchStatus(resolveBatchStatus(currentQty, expiryDate));

        return vo;
    }

    /**
     * 批次状态：已耗尽/已过期/临期/正常
     */
    private String resolveBatchStatus(BigDecimal currentQty, LocalDate expiryDate) {
        if (currentQty == null || currentQty.compareTo(BigDecimal.ZERO) <= 0) {
            return Constants.BATCH_STATUS_DEPLETED;
        }
        if (expiryDate != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
            if (days < 0) {
                return Constants.BATCH_STATUS_EXPIRED;
            }
            if (days <= 30) {
                return Constants.BATCH_STATUS_NEAR_EXPIRY;
            }
        }
        return Constants.BATCH_STATUS_NORMAL;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> analyze(MovementQueryDTO queryDTO) {
        String cacheKey = buildAnalyzeCacheKey(queryDTO);
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof Map) {
            return (Map<String, Object>) cached;
        }

        String startDate = queryDTO.getStartDate() != null ? queryDTO.getStartDate().atStartOfDay().toString() : null;
        String endDate = queryDTO.getEndDate() != null ? queryDTO.getEndDate().atTime(23, 59, 59).toString() : null;

        List<Map<String, Object>> trend = baseMapper.getMovementTrend(
                queryDTO.getItemType(), queryDTO.getItemId(), queryDTO.getWarehouseId(),
                queryDTO.getMovementType(), queryDTO.getAnomalyType(), queryDTO.getOperatorId(), startDate, endDate);
        List<Map<String, Object>> summaryRows = baseMapper.getMovementSummary(
                queryDTO.getItemType(), queryDTO.getItemId(), queryDTO.getWarehouseId(),
                queryDTO.getMovementType(), queryDTO.getAnomalyType(), queryDTO.getOperatorId(), startDate, endDate);

        // 明细列表（复用分页 list，限制导出量由前端分页控制，这里给全量列表供表格展示）
        List<InventoryMovementVO> list = list(queryDTO);

        // 统计汇总卡片
        BigDecimal totalIn = BigDecimal.ZERO;
        BigDecimal totalOut = BigDecimal.ZERO;
        long anomalyCount = 0L;
        for (Map<String, Object> row : summaryRows) {
            BigDecimal qty = toBigDecimal(row.get("totalQuantity"));
            if (Constants.MOVEMENT_DIRECTION_IN.equals(row.get("direction"))) {
                totalIn = totalIn.add(qty);
            } else {
                totalOut = totalOut.add(qty);
            }
            anomalyCount += toLong(row.get("anomalyCount"));
        }
        long totalCount = list.size();

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalIn", totalIn);
        summary.put("totalOut", totalOut);
        summary.put("totalCount", totalCount);
        summary.put("anomalyCount", anomalyCount);
        summary.put("byType", summaryRows);

        Map<String, Object> data = new HashMap<>();
        data.put("list", list);
        data.put("summary", summary);
        data.put("chartData", trend);

        redisTemplate.opsForValue().set(cacheKey, data, 5, TimeUnit.MINUTES);
        return data;
    }

    @Override
    public List<Map<String, Object>> getOperators() {
        return baseMapper.selectDistinctOperators();
    }

    // ============== 转换与工具 ==============

    private InventoryMovementVO convertToVO(InventoryMovement m) {
        InventoryMovementVO vo = new InventoryMovementVO();
        BeanUtils.copyProperties(m, vo);
        if (Constants.ITEM_TYPE_MATERIAL.equals(m.getItemType())) {
            Material material = materialMapper.selectById(m.getItemId());
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
                vo.setUnit(material.getUnit());
            }
        } else {
            Product product = productMapper.selectById(m.getItemId());
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
                vo.setUnit(product.getUnit());
            }
        }
        if (m.getWarehouseId() != null) {
            Warehouse warehouse = warehouseMapper.selectById(m.getWarehouseId());
            if (warehouse != null) {
                vo.setWarehouseName(warehouse.getWarehouseName());
            }
        }
        if (m.getOperatorId() != null) {
            User user = userMapper.selectById(m.getOperatorId());
            if (user != null) {
                vo.setOperatorName(user.getRealName());
            }
        }
        return vo;
    }

    private InventoryVO convertInventoryToVO(Inventory inventory) {
        InventoryVO vo = new InventoryVO();
        BeanUtils.copyProperties(inventory, vo);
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
        Warehouse warehouse = warehouseMapper.selectById(inventory.getWarehouseId());
        if (warehouse != null) {
            vo.setWarehouseName(warehouse.getWarehouseName());
        }
        if (inventory.getQuantity() != null && inventory.getAvgCost() != null) {
            vo.setTotalValue(inventory.getQuantity().multiply(inventory.getAvgCost()));
        }
        if (inventory.getExpiryDate() != null) {
            vo.setDaysToExpiry((int) ChronoUnit.DAYS.between(LocalDate.now(), inventory.getExpiryDate()));
        }
        return vo;
    }

    private String buildAnalyzeCacheKey(MovementQueryDTO q) {
        return ANALYZE_CACHE_PREFIX + String.join("_",
                String.valueOf(q.getItemType()), String.valueOf(q.getItemId()),
                String.valueOf(q.getWarehouseId()), String.valueOf(q.getMovementType()),
                String.valueOf(q.getAnomalyType()), String.valueOf(q.getOperatorId()),
                String.valueOf(q.getStartDate()), String.valueOf(q.getEndDate()),
                String.valueOf(q.getCurrent()), String.valueOf(q.getSize()));
    }

    private void evictAnalyzeCache() {
        try {
            Set<String> keys = redisTemplate.keys(ANALYZE_CACHE_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("清除异动分析缓存失败", e);
        }
    }

    private BigDecimal toBigDecimal(Object v) {
        if (v == null) return BigDecimal.ZERO;
        if (v instanceof BigDecimal) return (BigDecimal) v;
        return new BigDecimal(v.toString());
    }

    private long toLong(Object v) {
        if (v == null) return 0L;
        return Long.parseLong(v.toString());
    }
}
