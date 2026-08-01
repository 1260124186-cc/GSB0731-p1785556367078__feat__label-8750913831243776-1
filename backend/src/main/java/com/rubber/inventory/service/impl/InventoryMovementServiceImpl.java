package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.service.InventoryMovementService;
import com.rubber.inventory.vo.InventoryMovementVO;
import com.rubber.inventory.vo.MovementAnalysisVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 库存异动Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryMovementServiceImpl extends ServiceImpl<InventoryMovementMapper, InventoryMovement>
        implements InventoryMovementService {

    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final UserMapper userMapper;
    private final SystemConfigMapper systemConfigMapper;

    private static final String DEFAULT_ABNORMAL_RATIO = "0.5";
    private static final String DEFAULT_DUPLICATE_WINDOW = "5";

    @Override
    public PageResult<InventoryMovementVO> page(QueryDTO queryDTO) {
        Page<InventoryMovement> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryMovement> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(InventoryMovement::getMovementNo, queryDTO.getKeyword())
                    .or().like(InventoryMovement::getItemName, queryDTO.getKeyword())
                    .or().like(InventoryMovement::getBatchNo, queryDTO.getKeyword())
                    .or().like(InventoryMovement::getRelatedBillNo, queryDTO.getKeyword()));
        }
        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(InventoryMovement::getItemType, queryDTO.getItemType());
        }
        if (queryDTO.getItemId() != null) {
            wrapper.eq(InventoryMovement::getItemId, queryDTO.getItemId());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(InventoryMovement::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (StringUtils.hasText(queryDTO.getBatchNo())) {
            wrapper.eq(InventoryMovement::getBatchNo, queryDTO.getBatchNo());
        }
        if (StringUtils.hasText(queryDTO.getBizType())) {
            wrapper.eq(InventoryMovement::getBizType, queryDTO.getBizType());
        }
        if (StringUtils.hasText(queryDTO.getChangeType())) {
            wrapper.eq(InventoryMovement::getChangeType, queryDTO.getChangeType());
        }
        if (queryDTO.getOperatorId() != null) {
            wrapper.eq(InventoryMovement::getOperatorId, queryDTO.getOperatorId());
        }
        if (queryDTO.getStartDate() != null) {
            wrapper.ge(InventoryMovement::getOccurrenceTime, queryDTO.getStartDate().atStartOfDay());
        }
        if (queryDTO.getEndDate() != null) {
            wrapper.le(InventoryMovement::getOccurrenceTime, queryDTO.getEndDate().atTime(LocalTime.MAX));
        }

        wrapper.eq(InventoryMovement::getDeleted, 0)
                .orderByDesc(InventoryMovement::getOccurrenceTime);

        Page<InventoryMovement> result = this.page(page, wrapper);
        List<InventoryMovementVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public InventoryMovement recordMovement(Inventory inventory,
                                            BigDecimal beforeQuantity,
                                            String direction,
                                            String bizType,
                                            String changeType,
                                            BigDecimal quantity,
                                            BigDecimal unitPrice,
                                            String relatedBillType,
                                            Long relatedBillId,
                                            String relatedBillNo,
                                            Long operatorId,
                                            String remark) {
        InventoryMovement movement = new InventoryMovement();
        movement.setMovementNo(generateMovementNo());
        movement.setItemType(inventory.getItemType());
        movement.setItemId(inventory.getItemId());
        movement.setWarehouseId(inventory.getWarehouseId());
        movement.setStorageLocation(inventory.getStorageLocation());
        movement.setBatchNo(inventory.getBatchNo());
        movement.setBizType(bizType);
        movement.setDirection(direction);
        movement.setQuantity(quantity);
        movement.setBeforeQuantity(beforeQuantity);
        movement.setAfterQuantity(inventory.getQuantity());
        movement.setUnitPrice(unitPrice);
        if (unitPrice != null && quantity != null) {
            movement.setTotalAmount(quantity.multiply(unitPrice));
        }
        movement.setRelatedBillType(relatedBillType);
        movement.setRelatedBillId(relatedBillId);
        movement.setRelatedBillNo(relatedBillNo);
        movement.setOperatorId(operatorId);
        movement.setOccurrenceTime(LocalDateTime.now());
        movement.setRemark(remark);

        // 冗余物料/仓库信息
        fillItemInfo(movement, inventory);
        if (operatorId != null) {
            User user = userMapper.selectById(operatorId);
            if (user != null) {
                movement.setOperatorName(user.getRealName() != null ? user.getRealName() : user.getUsername());
            }
        }

        // 异动性质检测
        String detectedChangeType = detectChangeType(movement, changeType, beforeQuantity);
        movement.setChangeType(detectedChangeType);

        this.save(movement);
        log.debug("记录库存异动: 单号={}, 物料={}, 批次={}, 方向={}, 数量={}, 性质={}",
                movement.getMovementNo(), movement.getItemName(), movement.getBatchNo(),
                direction, quantity, detectedChangeType);
        return movement;
    }

    /**
     * 异动性质检测：人工调整显式指定 MANUAL；其余按异常波动/重复操作规则判定
     */
    private String detectChangeType(InventoryMovement movement, String specifiedChangeType, BigDecimal beforeQuantity) {
        if (StringUtils.hasText(specifiedChangeType)) {
            return specifiedChangeType;
        }
        // 人工调整类业务
        if (Constants.MOVEMENT_BIZ_ADJUST.equals(movement.getBizType())
                || Constants.MOVEMENT_BIZ_CHECK.equals(movement.getBizType())) {
            return Constants.CHANGE_TYPE_MANUAL;
        }

        // 异常波动判定：出库数量超过变动前库存的一定比例
        if (Constants.DIRECTION_OUT.equals(movement.getDirection())
                && beforeQuantity != null
                && beforeQuantity.compareTo(BigDecimal.ZERO) > 0) {
            try {
                BigDecimal ratio = new BigDecimal(getConfigValue("inventory.abnormal_ratio", DEFAULT_ABNORMAL_RATIO));
                if (movement.getQuantity().compareTo(beforeQuantity.multiply(ratio)) > 0) {
                    return Constants.CHANGE_TYPE_ABNORMAL;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        // 重复操作判定：时间窗口内相同物料/仓库/业务类型/方向/数量
        try {
            int windowMinutes = Integer.parseInt(
                    getConfigValue("inventory.duplicate_window_minutes", DEFAULT_DUPLICATE_WINDOW));
            LocalDateTime since = LocalDateTime.now().minusMinutes(windowMinutes);
            long dupCount = baseMapper.countRecentDuplicate(
                    movement.getItemType(), movement.getItemId(), movement.getWarehouseId(),
                    movement.getBizType(), movement.getDirection(), movement.getQuantity(), since);
            if (dupCount > 0) {
                return Constants.CHANGE_TYPE_DUPLICATE;
            }
        } catch (NumberFormatException ignored) {
        }

        return Constants.CHANGE_TYPE_NORMAL;
    }

    @Override
    public List<InventoryMovementVO> listByBatch(String batchNo, String itemType, Long itemId) {
        return baseMapper.selectByBatch(batchNo, itemType, itemId).stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<InventoryMovementVO> listByRelatedBill(String billType, Long billId) {
        return baseMapper.selectByRelatedBill(billType, billId).stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public MovementAnalysisVO analysis(QueryDTO queryDTO) {
        LocalDateTime startTime = queryDTO.getStartDate() != null
                ? queryDTO.getStartDate().atStartOfDay() : null;
        LocalDateTime endTime = queryDTO.getEndDate() != null
                ? queryDTO.getEndDate().atTime(LocalTime.MAX) : null;
        String itemType = queryDTO.getItemType();
        Long itemId = queryDTO.getItemId();
        Long warehouseId = queryDTO.getWarehouseId();
        String batchNo = queryDTO.getBatchNo();
        String bizType = queryDTO.getBizType();
        String changeType = queryDTO.getChangeType();
        Long operatorId = queryDTO.getOperatorId();
        Long supplierId = queryDTO.getSupplierId();
        String batchStatus = queryDTO.getBatchStatus();

        MovementAnalysisVO vo = new MovementAnalysisVO();

        // 按日趋势
        List<Map<String, Object>> trend = baseMapper.selectMovementTrend(
                startTime, endTime, itemType, itemId, warehouseId, batchNo,
                bizType, changeType, operatorId, supplierId, batchStatus);
        vo.setTrend(trend);

        // 汇总
        BigDecimal totalIn = BigDecimal.ZERO;
        BigDecimal totalOut = BigDecimal.ZERO;
        long movementCount = 0;
        for (Map<String, Object> day : trend) {
            totalIn = totalIn.add(toBigDecimal(day.get("inQuantity")));
            totalOut = totalOut.add(toBigDecimal(day.get("outQuantity")));
            movementCount += toInt(day.get("movementCount"));
        }
        vo.setTotalMovements(movementCount);
        vo.setTotalInQuantity(totalIn);
        vo.setTotalOutQuantity(totalOut);
        vo.setNetChange(totalIn.subtract(totalOut));

        // 按业务类型/性质统计
        List<Map<String, Object>> bizTypeStats = baseMapper.selectByBizType(
                startTime, endTime, itemType, itemId, warehouseId, batchNo,
                bizType, changeType, operatorId, supplierId, batchStatus);
        vo.setByBizType(bizTypeStats);

        Map<String, Long> changeTypeCount = new HashMap<>();
        for (Map<String, Object> stat : bizTypeStats) {
            String ct = (String) stat.get("changeType");
            long cnt = toInt(stat.get("count"));
            changeTypeCount.merge(ct, cnt, Long::sum);
        }
        List<Map<String, Object>> byChangeType = new ArrayList<>();
        changeTypeCount.forEach((k, v) -> {
            Map<String, Object> m = new HashMap<>();
            m.put("changeType", k);
            m.put("count", v);
            byChangeType.add(m);
        });
        vo.setByChangeType(byChangeType);

        vo.setAbnormalCount(changeTypeCount.getOrDefault(Constants.CHANGE_TYPE_ABNORMAL, 0L));
        vo.setDuplicateCount(changeTypeCount.getOrDefault(Constants.CHANGE_TYPE_DUPLICATE, 0L));
        vo.setManualCount(changeTypeCount.getOrDefault(Constants.CHANGE_TYPE_MANUAL, 0L));

        // 按物料/仓库/操作人统计
        vo.setByItem(baseMapper.selectByItem(
                startTime, endTime, itemType, itemId, warehouseId, batchNo,
                bizType, changeType, operatorId, supplierId, batchStatus));
        vo.setByWarehouse(baseMapper.selectByWarehouse(
                startTime, endTime, itemType, itemId, warehouseId, batchNo,
                bizType, changeType, operatorId, supplierId, batchStatus));
        vo.setByOperator(baseMapper.selectByOperator(
                startTime, endTime, itemType, itemId, warehouseId, batchNo,
                bizType, changeType, operatorId, supplierId, batchStatus));

        return vo;
    }

    @Override
    public List<Map<String, Object>> trend(LocalDateTime startTime, LocalDateTime endTime,
                                           String itemType, Long warehouseId) {
        return baseMapper.selectMovementTrend(startTime, endTime, itemType, null,
                warehouseId, null, null, null, null, null, null);
    }

    @Override
    public List<Map<String, Object>> listOperators() {
        return baseMapper.listOperators();
    }

    @Override
    public String generateMovementNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = Constants.MOVEMENT_NO_PREFIX + dateStr;
        long count = this.count(new LambdaQueryWrapper<InventoryMovement>()
                .likeRight(InventoryMovement::getMovementNo, prefix));
        return prefix + String.format("%05d", count + 1);
    }

    private void fillItemInfo(InventoryMovement movement, Inventory inventory) {
        if (Constants.ITEM_TYPE_MATERIAL.equals(inventory.getItemType())) {
            Material material = materialMapper.selectById(inventory.getItemId());
            if (material != null) {
                movement.setItemCode(material.getMaterialCode());
                movement.setItemName(material.getMaterialName());
                movement.setSpecification(material.getSpec());
            }
        } else {
            Product product = productMapper.selectById(inventory.getItemId());
            if (product != null) {
                movement.setItemCode(product.getProductCode());
                movement.setItemName(product.getProductName());
                movement.setSpecification(product.getSpec());
            }
        }
        if (inventory.getWarehouseId() != null) {
            Warehouse warehouse = warehouseMapper.selectById(inventory.getWarehouseId());
            if (warehouse != null) {
                movement.setWarehouseName(warehouse.getWarehouseName());
            }
        }
    }

    private InventoryMovementVO convertToVO(InventoryMovement movement) {
        InventoryMovementVO vo = new InventoryMovementVO();
        BeanUtils.copyProperties(movement, vo);
        return vo;
    }

    private String getConfigValue(String key, String defaultValue) {
        SystemConfig config = systemConfigMapper.selectOne(
                new LambdaQueryWrapper<SystemConfig>().eq(SystemConfig::getConfigKey, key));
        return config != null && StringUtils.hasText(config.getConfigValue())
                ? config.getConfigValue() : defaultValue;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        return new BigDecimal(value.toString());
    }

    private int toInt(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).intValue();
        return Integer.parseInt(value.toString());
    }
}
