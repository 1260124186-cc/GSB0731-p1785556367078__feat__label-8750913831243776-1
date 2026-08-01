package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.BatchTransactionQueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.vo.BatchTransactionVO;
import com.rubber.inventory.vo.BatchVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchServiceImpl extends ServiceImpl<BatchMapper, Batch> implements BatchService {

    private final BatchMapper batchMapper;
    private final BatchTransactionMapper transactionMapper;
    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final SupplierMapper supplierMapper;
    private final CustomerMapper customerMapper;
    private final InventoryMapper inventoryMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Batch getOrCreateBatch(String batchNo, String itemType, Long itemId,
                                   Long warehouseId, String storageLocation,
                                   String sourceType, Long sourceId, String sourceNo,
                                   Long supplierId, Long customerId,
                                   BigDecimal initialQuantity, String unit, BigDecimal unitPrice,
                                   LocalDate productionDate, LocalDate expiryDate,
                                   Long operatorId, String remark) {
        Batch batch = this.getOne(
                new LambdaQueryWrapper<Batch>()
                        .eq(Batch::getBatchNo, batchNo)
                        .eq(Batch::getDeleted, 0)
        );

        if (batch != null) {
            if (StringUtils.hasText(storageLocation)) batch.setStorageLocation(storageLocation);
            if (unitPrice != null && batch.getUnitPrice() == null) batch.setUnitPrice(unitPrice);
            if (productionDate != null && batch.getProductionDate() == null) batch.setProductionDate(productionDate);
            if (expiryDate != null && batch.getExpiryDate() == null) batch.setExpiryDate(expiryDate);
            if (supplierId != null && batch.getSupplierId() == null) batch.setSupplierId(supplierId);
            this.updateById(batch);
            return batch;
        }

        batch = new Batch();
        batch.setBatchNo(batchNo);
        batch.setItemType(itemType);
        batch.setItemId(itemId);
        batch.setWarehouseId(warehouseId);
        batch.setStorageLocation(storageLocation);
        batch.setSourceType(sourceType);
        batch.setSourceId(sourceId);
        batch.setSourceNo(sourceNo);
        batch.setSupplierId(supplierId);
        batch.setCustomerId(customerId);
        batch.setProductionDate(productionDate);
        batch.setExpiryDate(expiryDate);
        batch.setInitialQuantity(initialQuantity != null ? initialQuantity : BigDecimal.ZERO);
        batch.setCurrentQuantity(BigDecimal.ZERO);
        batch.setUnit(unit);
        batch.setUnitPrice(unitPrice);
        batch.setBatchStatus(Constants.BATCH_STATUS_ACTIVE);
        batch.setOperatorId(operatorId);
        batch.setRemark(remark);
        this.save(batch);

        return batch;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordTransaction(String batchNo, String itemType, Long itemId,
                                   Long warehouseId, String storageLocation,
                                   String transactionType, String direction,
                                   BigDecimal quantity, BigDecimal beforeQuantity,
                                   BigDecimal unitPrice,
                                   String sourceType, Long sourceId, String sourceNo,
                                   Long operatorId, String operatorName, String remark) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        Batch batch = this.getOne(
                new LambdaQueryWrapper<Batch>()
                        .eq(Batch::getBatchNo, batchNo)
                        .eq(Batch::getDeleted, 0)
        );

        if (batch == null) {
            batch = new Batch();
            batch.setBatchNo(batchNo);
            batch.setItemType(itemType);
            batch.setItemId(itemId);
            batch.setWarehouseId(warehouseId);
            batch.setStorageLocation(storageLocation);
            batch.setSourceType(sourceType);
            batch.setSourceId(sourceId);
            batch.setSourceNo(sourceNo);
            batch.setInitialQuantity(BigDecimal.ZERO);
            batch.setCurrentQuantity(BigDecimal.ZERO);
            batch.setUnitPrice(unitPrice);
            batch.setBatchStatus(Constants.BATCH_STATUS_ACTIVE);
            batch.setOperatorId(operatorId);
            this.save(batch);
        } else {
            if (StringUtils.hasText(storageLocation)) batch.setStorageLocation(storageLocation);
            if (unitPrice != null && batch.getUnitPrice() == null) batch.setUnitPrice(unitPrice);
            if (warehouseId != null && batch.getWarehouseId() == null) batch.setWarehouseId(warehouseId);
            if (sourceId != null && batch.getSourceId() == null) {
                batch.setSourceType(sourceType);
                batch.setSourceId(sourceId);
                batch.setSourceNo(sourceNo);
            }
        }

        BigDecimal safeBefore = beforeQuantity != null ? beforeQuantity : BigDecimal.ZERO;
        BigDecimal afterQuantity = Constants.TXN_DIRECTION_IN.equals(direction)
                ? safeBefore.add(quantity)
                : safeBefore.subtract(quantity);

        BatchTransaction txn = new BatchTransaction();
        txn.setBatchId(batch.getId());
        txn.setBatchNo(batchNo);
        txn.setItemType(itemType);
        txn.setItemId(itemId);
        txn.setWarehouseId(warehouseId);
        txn.setStorageLocation(storageLocation);
        txn.setTransactionType(transactionType);
        txn.setDirection(direction);
        txn.setQuantity(quantity);
        txn.setBeforeQuantity(safeBefore);
        txn.setAfterQuantity(afterQuantity);
        txn.setUnitPrice(unitPrice);
        txn.setSourceType(sourceType);
        txn.setSourceId(sourceId);
        txn.setSourceNo(sourceNo);
        txn.setOperatorId(operatorId);
        txn.setOperatorName(operatorName);
        txn.setTransactionTime(LocalDateTime.now());
        txn.setRemark(remark);

        detectAbnormal(txn, batch, quantity, sourceNo);
        transactionMapper.insert(txn);

        if (Constants.TXN_DIRECTION_IN.equals(direction)
                && (Constants.TXN_TYPE_MATERIAL_IN.equals(transactionType)
                || Constants.TXN_TYPE_ADJUST_IN.equals(transactionType)
                || Constants.TXN_TYPE_CHECK.equals(transactionType))) {
            if (batch.getInitialQuantity() == null
                    || batch.getInitialQuantity().compareTo(BigDecimal.ZERO) == 0) {
                batch.setInitialQuantity(quantity);
            }
        }

        this.updateById(batch);
        syncBatchQuantity(batchNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordTransactions(List<TransactionCommand> commands) {
        if (commands == null || commands.isEmpty()) return;
        for (TransactionCommand cmd : commands) {
            recordTransaction(
                    cmd.getBatchNo(), cmd.getItemType(), cmd.getItemId(),
                    cmd.getWarehouseId(), cmd.getStorageLocation(),
                    cmd.getTransactionType(), cmd.getDirection(),
                    cmd.getQuantity(), cmd.getBeforeQuantity(),
                    cmd.getUnitPrice(),
                    cmd.getSourceType(), cmd.getSourceId(), cmd.getSourceNo(),
                    cmd.getOperatorId(), cmd.getOperatorName(), cmd.getRemark()
            );
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reverseTransactionsBySource(String sourceType, Long sourceId,
                                              Long operatorId, String operatorName, String reason) {
        if (sourceId == null || !StringUtils.hasText(sourceType)) return;

        List<BatchTransaction> originals = transactionMapper.selectList(
                new LambdaQueryWrapper<BatchTransaction>()
                        .eq(BatchTransaction::getSourceType, sourceType)
                        .eq(BatchTransaction::getSourceId, sourceId)
                        .eq(BatchTransaction::getDeleted, 0)
                        .orderByAsc(BatchTransaction::getTransactionTime)
        );

        Set<String> affectedBatchNos = new HashSet<>();
        for (BatchTransaction original : originals) {
            String reverseDirection = Constants.TXN_DIRECTION_IN.equals(original.getDirection())
                    ? Constants.TXN_DIRECTION_OUT : Constants.TXN_DIRECTION_IN;

            BigDecimal currentInventoryQty = inventoryMapper.sumQuantityByBatchNo(original.getBatchNo());
            if (currentInventoryQty == null) currentInventoryQty = BigDecimal.ZERO;

            recordTransaction(
                    original.getBatchNo(),
                    original.getItemType(),
                    original.getItemId(),
                    original.getWarehouseId(),
                    original.getStorageLocation(),
                    original.getTransactionType(),
                    reverseDirection,
                    original.getQuantity(),
                    currentInventoryQty,
                    original.getUnitPrice(),
                    sourceType,
                    sourceId,
                    original.getSourceNo(),
                    operatorId,
                    operatorName,
                    (reason != null ? reason : "冲正") + " - 原单号:" + original.getSourceNo()
            );
            affectedBatchNos.add(original.getBatchNo());
        }

        for (String batchNo : affectedBatchNos) {
            syncBatchQuantity(batchNo);
        }
    }

    private void detectAbnormal(BatchTransaction txn, Batch batch, BigDecimal changeQuantity, String sourceBillNo) {
        txn.setIsAbnormal(0);

        if (txn.getAfterQuantity() != null && txn.getAfterQuantity().compareTo(BigDecimal.ZERO) < 0) {
            txn.setIsAbnormal(1);
            txn.setAbnormalType(Constants.ABNORMAL_NEGATIVE_STOCK);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        if (hour < 6 || hour >= 22) {
            txn.setIsAbnormal(1);
            txn.setAbnormalType(Constants.ABNORMAL_UNUSUAL_TIME);
        }

        if (batch.getCurrentQuantity() != null
                && batch.getCurrentQuantity().compareTo(BigDecimal.ZERO) > 0
                && changeQuantity != null) {
            BigDecimal ratio = changeQuantity.abs().divide(batch.getCurrentQuantity(), 4, BigDecimal.ROUND_HALF_UP);
            if (ratio.compareTo(Constants.LARGE_FLUCTUATION_RATIO) > 0) {
                txn.setIsAbnormal(1);
                txn.setAbnormalType(Constants.ABNORMAL_LARGE_FLUCTUATION);
            }
        }

        if (batch.getId() != null && StringUtils.hasText(sourceBillNo)) {
            Long repeatCount = transactionMapper.selectCount(
                    new LambdaQueryWrapper<BatchTransaction>()
                            .eq(BatchTransaction::getBatchId, batch.getId())
                            .eq(BatchTransaction::getSourceNo, sourceBillNo)
                            .eq(BatchTransaction::getTransactionType, txn.getTransactionType())
                            .eq(BatchTransaction::getDirection, txn.getDirection())
                            .ne(BatchTransaction::getId, txn.getId())
                            .eq(BatchTransaction::getDeleted, 0)
                            .last("LIMIT 1")
            );
            if (repeatCount != null && repeatCount > 0) {
                txn.setIsAbnormal(1);
                txn.setAbnormalType(Constants.ABNORMAL_REPEAT);
            }
        }
    }

    private void updateBatchStatusByQuantity(Batch batch) {
        if (batch.getCurrentQuantity() != null
                && batch.getCurrentQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            batch.setBatchStatus(Constants.BATCH_STATUS_EXHAUSTED);
        } else if (batch.getExpiryDate() != null
                && batch.getExpiryDate().isBefore(LocalDate.now())) {
            batch.setBatchStatus(Constants.BATCH_STATUS_EXPIRED);
        } else {
            if (Constants.BATCH_STATUS_EXHAUSTED.equals(batch.getBatchStatus())
                    || Constants.BATCH_STATUS_EXPIRED.equals(batch.getBatchStatus())
                    || !StringUtils.hasText(batch.getBatchStatus())) {
                batch.setBatchStatus(Constants.BATCH_STATUS_ACTIVE);
            }
        }
    }

    @Override
    public PageResult<BatchVO> pageBatches(String itemType, Long itemId, Long warehouseId,
                                            String batchStatus, String keyword,
                                            Integer current, Integer size) {
        List<Map<String, Object>> list = batchMapper.selectBatchList(
                itemType, itemId, warehouseId, batchStatus, keyword);

        int total = list.size();
        int start = (current - 1) * size;
        int end = Math.min(start + size, total);

        List<BatchVO> voList = start < end
                ? list.subList(start, end).stream().map(this::mapToBatchVO).collect(Collectors.toList())
                : Collections.emptyList();

        return new PageResult<>(current, size, total, voList);
    }

    @Override
    public BatchVO getBatchDetail(String batchNo) {
        Map<String, Object> detail = batchMapper.selectBatchDetailByNo(batchNo);
        if (detail == null) return null;
        return mapToBatchVO(detail);
    }

    @Override
    public List<Map<String, Object>> getBatchTransactions(String batchNo) {
        return transactionMapper.selectByBatchNo(batchNo);
    }

    @Override
    public PageResult<BatchTransactionVO> pageTransactions(BatchTransactionQueryDTO queryDTO) {
        Page<Map<String, Object>> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LocalDateTime startTime = queryDTO.getStartDate() != null
                ? queryDTO.getStartDate().atStartOfDay() : null;
        LocalDateTime endTime = queryDTO.getEndDate() != null
                ? queryDTO.getEndDate().atTime(LocalTime.MAX) : null;

        IPage<Map<String, Object>> result = transactionMapper.selectTransactionPage(
                page,
                queryDTO.getItemType(),
                queryDTO.getItemId(),
                queryDTO.getWarehouseId(),
                queryDTO.getTransactionType(),
                queryDTO.getDirection(),
                queryDTO.getOperatorId(),
                queryDTO.getBatchNo(),
                queryDTO.getIsAbnormal(),
                startTime,
                endTime,
                queryDTO.getKeyword()
        );

        List<BatchTransactionVO> voList = result.getRecords().stream()
                .map(this::mapToTransactionVO)
                .collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public Map<String, Object> getTransactionStatistics(LocalDate startDate, LocalDate endDate,
                                                         String itemType, Long itemId, Long warehouseId, Long operatorId) {
        Map<String, Object> stats = new HashMap<>();

        LocalDateTime startTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;

        List<Map<String, Object>> distribution = transactionMapper.selectTypeDistribution(itemType, itemId, warehouseId, operatorId, startTime, endTime);

        int totalCount = 0;
        BigDecimal totalInQuantity = BigDecimal.ZERO;
        BigDecimal totalOutQuantity = BigDecimal.ZERO;

        for (Map<String, Object> item : distribution) {
            int count = ((Number) item.get("count")).intValue();
            totalCount += count;
            BigDecimal qty = toBigDecimal(item.get("totalQuantity"));
            if ("IN".equals(item.get("direction"))) {
                totalInQuantity = totalInQuantity.add(qty);
            } else {
                totalOutQuantity = totalOutQuantity.add(qty);
            }
        }

        int abnormalCount = transactionMapper.countAbnormalByFilter(itemType, itemId, warehouseId, operatorId, startTime, endTime);

        stats.put("totalCount", totalCount);
        stats.put("totalInQuantity", totalInQuantity);
        stats.put("totalOutQuantity", totalOutQuantity);
        stats.put("netQuantity", totalInQuantity.subtract(totalOutQuantity));
        stats.put("abnormalCount", abnormalCount);
        stats.put("distribution", distribution);

        return stats;
    }

    @Override
    public List<Map<String, Object>> getDailyTrend(LocalDate startDate, LocalDate endDate,
                                                    String itemType, Long itemId, Long warehouseId, Long operatorId) {
        LocalDateTime startTime = startDate != null ? startDate.atStartOfDay() : LocalDate.now().minusDays(30).atStartOfDay();
        LocalDateTime endTime = endDate != null ? endDate.atTime(LocalTime.MAX) : LocalDateTime.now();
        return transactionMapper.selectDailyTrend(itemType, itemId, warehouseId, operatorId, startTime, endTime);
    }

    @Override
    public List<Map<String, Object>> getTypeDistribution(LocalDate startDate, LocalDate endDate,
                                                          String itemType, Long itemId, Long warehouseId, Long operatorId) {
        LocalDateTime startTime = startDate != null ? startDate.atStartOfDay() : null;
        LocalDateTime endTime = endDate != null ? endDate.atTime(LocalTime.MAX) : null;
        return transactionMapper.selectTypeDistribution(itemType, itemId, warehouseId, operatorId, startTime, endTime);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBatchStatus(Long batchId, String status, Long operatorId, String remark) {
        Batch batch = this.getById(batchId);
        if (batch != null) {
            batch.setBatchStatus(status);
            this.updateById(batch);
            log.info("批次状态更新: batchNo={}, status={}, operator={}", batch.getBatchNo(), status, operatorId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncBatchQuantity(String batchNo) {
        if (!StringUtils.hasText(batchNo)) return;
        Batch batch = this.getOne(
                new LambdaQueryWrapper<Batch>()
                        .eq(Batch::getBatchNo, batchNo)
                        .eq(Batch::getDeleted, 0)
        );
        if (batch == null) return;

        BigDecimal actualQty = inventoryMapper.sumQuantityByBatchNo(batchNo);
        if (actualQty == null) actualQty = BigDecimal.ZERO;

        batch.setCurrentQuantity(actualQty);

        if (actualQty.compareTo(BigDecimal.ZERO) <= 0) {
            batch.setBatchStatus(Constants.BATCH_STATUS_EXHAUSTED);
        } else if (batch.getExpiryDate() != null
                && batch.getExpiryDate().isBefore(LocalDate.now())) {
            batch.setBatchStatus(Constants.BATCH_STATUS_EXPIRED);
        } else if (!Constants.BATCH_STATUS_FROZEN.equals(batch.getBatchStatus())) {
            batch.setBatchStatus(Constants.BATCH_STATUS_ACTIVE);
        }

        this.updateById(batch);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncBatchQuantity(List<String> batchNos) {
        if (batchNos == null || batchNos.isEmpty()) return;
        for (String batchNo : batchNos) {
            syncBatchQuantity(batchNo);
        }
    }

    @Override
    public List<BatchVO> getBatchesByItem(String itemType, Long itemId, Long warehouseId) {
        LambdaQueryWrapper<Batch> wrapper = new LambdaQueryWrapper<Batch>()
                .eq(Batch::getItemType, itemType)
                .eq(Batch::getItemId, itemId)
                .eq(Batch::getDeleted, 0)
                .gt(Batch::getCurrentQuantity, BigDecimal.ZERO)
                .orderByDesc(Batch::getCreateTime);
        if (warehouseId != null) {
            wrapper.eq(Batch::getWarehouseId, warehouseId);
        }
        List<Batch> batches = this.list(wrapper);
        return batches.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    private BatchVO convertToVO(Batch batch) {
        BatchVO vo = new BatchVO();
        BeanUtils.copyProperties(batch, vo);

        if (Constants.ITEM_TYPE_MATERIAL.equals(batch.getItemType())) {
            Material m = materialMapper.selectById(batch.getItemId());
            if (m != null) {
                vo.setItemCode(m.getMaterialCode());
                vo.setItemName(m.getMaterialName());
                if (vo.getUnit() == null) vo.setUnit(m.getUnit());
            }
        } else {
            Product p = productMapper.selectById(batch.getItemId());
            if (p != null) {
                vo.setItemCode(p.getProductCode());
                vo.setItemName(p.getProductName());
                if (vo.getUnit() == null) vo.setUnit(p.getUnit());
            }
        }

        if (batch.getWarehouseId() != null) {
            Warehouse w = warehouseMapper.selectById(batch.getWarehouseId());
            if (w != null) vo.setWarehouseName(w.getWarehouseName());
        }

        if (batch.getSupplierId() != null) {
            Supplier s = supplierMapper.selectById(batch.getSupplierId());
            if (s != null) vo.setSupplierName(s.getSupplierName());
        }

        if (batch.getExpiryDate() != null) {
            vo.setDaysToExpiry((int) ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiryDate()));
        }

        return vo;
    }

    private BatchVO mapToBatchVO(Map<String, Object> map) {
        BatchVO vo = new BatchVO();
        vo.setId(toLong(map.get("id")));
        vo.setBatchNo((String) map.get("batchNo"));
        vo.setItemType((String) map.get("itemType"));
        vo.setItemId(toLong(map.get("itemId")));
        vo.setItemCode((String) map.get("itemCode"));
        vo.setItemName((String) map.get("itemName"));
        vo.setWarehouseId(toLong(map.get("warehouseId")));
        vo.setWarehouseName((String) map.get("warehouseName"));
        vo.setStorageLocation((String) map.get("storageLocation"));
        vo.setSupplierId(toLong(map.get("supplierId")));
        vo.setSupplierName((String) map.get("supplierName"));
        vo.setCustomerId(toLong(map.get("customerId")));
        vo.setCustomerName((String) map.get("customerName"));
        vo.setSourceType((String) map.get("sourceType"));
        vo.setSourceId(toLong(map.get("sourceId")));
        vo.setSourceNo((String) map.get("sourceNo"));
        vo.setInitialQuantity(toBigDecimal(map.get("initialQuantity")));
        vo.setCurrentQuantity(toBigDecimal(map.get("currentQuantity")));
        vo.setUnit((String) map.get("unit"));
        vo.setUnitPrice(toBigDecimal(map.get("unitPrice")));
        vo.setBatchStatus((String) map.get("batchStatus"));
        vo.setRemark((String) map.get("remark"));

        Object prodDate = map.get("productionDate");
        if (prodDate instanceof LocalDate) vo.setProductionDate((LocalDate) prodDate);
        Object expDate = map.get("expiryDate");
        if (expDate instanceof LocalDate) {
            vo.setExpiryDate((LocalDate) expDate);
            vo.setDaysToExpiry((int) ChronoUnit.DAYS.between(LocalDate.now(), (LocalDate) expDate));
        }

        Object createTime = map.get("createTime");
        if (createTime instanceof LocalDateTime) vo.setCreateTime((LocalDateTime) createTime);

        return vo;
    }

    private BatchTransactionVO mapToTransactionVO(Map<String, Object> map) {
        BatchTransactionVO vo = new BatchTransactionVO();
        vo.setId(toLong(map.get("id")));
        vo.setBatchId(toLong(map.get("batchId")));
        vo.setBatchNo((String) map.get("batchNo"));
        vo.setItemType((String) map.get("itemType"));
        vo.setItemId(toLong(map.get("itemId")));
        vo.setItemCode((String) map.get("itemCode"));
        vo.setItemName((String) map.get("itemName"));
        vo.setWarehouseId(toLong(map.get("warehouseId")));
        vo.setWarehouseName((String) map.get("warehouseName"));
        vo.setStorageLocation((String) map.get("storageLocation"));
        vo.setTransactionType((String) map.get("transactionType"));
        vo.setDirection((String) map.get("direction"));
        vo.setQuantity(toBigDecimal(map.get("quantity")));
        vo.setBeforeQuantity(toBigDecimal(map.get("beforeQuantity")));
        vo.setAfterQuantity(toBigDecimal(map.get("afterQuantity")));
        vo.setUnitPrice(toBigDecimal(map.get("unitPrice")));
        vo.setSourceType((String) map.get("sourceType"));
        vo.setSourceId(toLong(map.get("sourceId")));
        vo.setSourceNo((String) map.get("sourceNo"));
        vo.setRelatedBatchNo((String) map.get("relatedBatchNo"));
        vo.setOperatorId(toLong(map.get("operatorId")));
        vo.setOperatorName((String) map.get("operatorName"));
        vo.setRemark((String) map.get("remark"));
        vo.setIsAbnormal(toInt(map.get("isAbnormal")));
        vo.setAbnormalType((String) map.get("abnormalType"));

        Object txnTime = map.get("transactionTime");
        if (txnTime instanceof LocalDateTime) vo.setTransactionTime((LocalDateTime) txnTime);
        Object createTime = map.get("createTime");
        if (createTime instanceof LocalDateTime) vo.setCreateTime((LocalDateTime) createTime);

        return vo;
    }

    private Long toLong(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        return Long.parseLong(val.toString());
    }

    private Integer toInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        return Integer.parseInt(val.toString());
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        return new BigDecimal(val.toString());
    }
}
