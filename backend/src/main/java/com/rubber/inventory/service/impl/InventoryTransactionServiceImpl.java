package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.InventoryTransaction;
import com.rubber.inventory.entity.Material;
import com.rubber.inventory.entity.Product;
import com.rubber.inventory.entity.User;
import com.rubber.inventory.entity.Warehouse;
import com.rubber.inventory.mapper.InventoryTransactionMapper;
import com.rubber.inventory.mapper.MaterialMapper;
import com.rubber.inventory.mapper.ProductMapper;
import com.rubber.inventory.mapper.UserMapper;
import com.rubber.inventory.mapper.WarehouseMapper;
import com.rubber.inventory.service.InventoryTransactionService;
import com.rubber.inventory.vo.InventoryTransactionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 库存异动Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryTransactionServiceImpl extends ServiceImpl<InventoryTransactionMapper, InventoryTransaction>
        implements InventoryTransactionService {

    /**
     * 重复操作判定窗口（分钟）
     */
    private static final int REPEAT_WINDOW_MINUTES = 10;

    /**
     * 异常波动判定比例：单次出库/调整超过变动前库存的 50%
     */
    private static final BigDecimal ABNORMAL_OUT_RATIO = new BigDecimal("0.5");

    /**
     * 异常波动判定比例：单次入库超过变动前库存的 100%
     */
    private static final BigDecimal ABNORMAL_IN_RATIO = new BigDecimal("1");

    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final WarehouseMapper warehouseMapper;
    private final UserMapper userMapper;

    @Override
    public void record(InventoryTransaction transaction) {
        if (transaction.getTransTime() == null) {
            transaction.setTransTime(LocalDateTime.now());
        }
        if (!StringUtils.hasText(transaction.getAnomalyType())) {
            transaction.setAnomalyType(detectAnomalyType(transaction));
        }
        this.save(transaction);
    }

    @Override
    public PageResult<InventoryTransactionVO> page(QueryDTO queryDTO) {
        Page<InventoryTransaction> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryTransaction> wrapper = buildWrapper(queryDTO);
        wrapper.orderByDesc(InventoryTransaction::getTransTime);

        Page<InventoryTransaction> result = this.page(page, wrapper);
        List<InventoryTransactionVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public List<InventoryTransactionVO> listForExport(QueryDTO queryDTO) {
        LambdaQueryWrapper<InventoryTransaction> wrapper = buildWrapper(queryDTO);
        wrapper.orderByDesc(InventoryTransaction::getTransTime).last("LIMIT 5000");
        return this.list(wrapper).stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<InventoryTransactionVO> listByBatch(String itemType, Long itemId, String batchNo) {
        List<InventoryTransaction> list = this.list(
                new LambdaQueryWrapper<InventoryTransaction>()
                        .eq(InventoryTransaction::getItemType, itemType)
                        .eq(InventoryTransaction::getItemId, itemId)
                        .eq(InventoryTransaction::getBatchNo, batchNo)
                        .eq(InventoryTransaction::getDeleted, 0)
                        .orderByAsc(InventoryTransaction::getTransTime)
        );
        return list.stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    public List<Map<String, Object>> listOperators() {
        List<InventoryTransaction> rows = this.list(
                new LambdaQueryWrapper<InventoryTransaction>()
                        .select(InventoryTransaction::getOperatorId)
                        .isNotNull(InventoryTransaction::getOperatorId)
                        .eq(InventoryTransaction::getDeleted, 0)
                        .groupBy(InventoryTransaction::getOperatorId)
        );
        List<Map<String, Object>> operators = new java.util.ArrayList<>();
        for (InventoryTransaction row : rows) {
            User operator = userMapper.selectById(row.getOperatorId());
            Map<String, Object> item = new java.util.HashMap<>();
            item.put("operatorId", row.getOperatorId());
            item.put("operatorName", operator != null
                    ? (operator.getRealName() != null ? operator.getRealName() : operator.getUsername())
                    : "未知用户");
            operators.add(item);
        }
        return operators;
    }

    private LambdaQueryWrapper<InventoryTransaction> buildWrapper(QueryDTO queryDTO) {
        LambdaQueryWrapper<InventoryTransaction> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getItemType())) {
            wrapper.eq(InventoryTransaction::getItemType, queryDTO.getItemType());
        }
        if (queryDTO.getItemId() != null) {
            wrapper.eq(InventoryTransaction::getItemId, queryDTO.getItemId());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(InventoryTransaction::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (StringUtils.hasText(queryDTO.getChangeType())) {
            wrapper.eq(InventoryTransaction::getChangeType, queryDTO.getChangeType());
        }
        if (StringUtils.hasText(queryDTO.getAnomalyType())) {
            wrapper.eq(InventoryTransaction::getAnomalyType, queryDTO.getAnomalyType());
        }
        if (StringUtils.hasText(queryDTO.getBizType())) {
            wrapper.eq(InventoryTransaction::getBizType, queryDTO.getBizType());
        }
        if (queryDTO.getOperatorId() != null) {
            wrapper.eq(InventoryTransaction::getOperatorId, queryDTO.getOperatorId());
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(InventoryTransaction::getBatchNo, queryDTO.getKeyword())
                    .or().like(InventoryTransaction::getBizNo, queryDTO.getKeyword()));
        }
        if (queryDTO.getStartDate() != null) {
            wrapper.ge(InventoryTransaction::getTransTime, queryDTO.getStartDate().atStartOfDay());
        }
        if (queryDTO.getEndDate() != null) {
            wrapper.lt(InventoryTransaction::getTransTime, queryDTO.getEndDate().plusDays(1).atStartOfDay());
        }
        wrapper.eq(InventoryTransaction::getDeleted, 0);
        return wrapper;
    }

    /**
     * 异常类型判定，优先级：重复操作 > 异常波动 > 人工调整 > 正常出入库
     */
    private String detectAnomalyType(InventoryTransaction tx) {
        // 重复操作：短时间窗口内同人、同物料、同批次、同类型、同数量的相同变动
        long repeatCount = this.count(
                new LambdaQueryWrapper<InventoryTransaction>()
                        .eq(InventoryTransaction::getItemType, tx.getItemType())
                        .eq(InventoryTransaction::getItemId, tx.getItemId())
                        .eq(InventoryTransaction::getBatchNo, tx.getBatchNo())
                        .eq(InventoryTransaction::getChangeType, tx.getChangeType())
                        .eq(InventoryTransaction::getBizType, tx.getBizType())
                        .eq(InventoryTransaction::getChangeQuantity, tx.getChangeQuantity())
                        .eq(tx.getOperatorId() != null, InventoryTransaction::getOperatorId, tx.getOperatorId())
                        .ge(InventoryTransaction::getTransTime, tx.getTransTime().minusMinutes(REPEAT_WINDOW_MINUTES))
                        .eq(InventoryTransaction::getDeleted, 0)
        );
        if (repeatCount > 0) {
            return Constants.ANOMALY_TYPE_REPEAT;
        }

        // 异常波动：单次变动数量占变动前库存比例过大（ADJUST 带符号，取绝对值判定）
        BigDecimal before = tx.getBeforeQuantity() != null ? tx.getBeforeQuantity() : BigDecimal.ZERO;
        BigDecimal changeAbs = tx.getChangeQuantity() != null ? tx.getChangeQuantity().abs() : BigDecimal.ZERO;
        if (before.compareTo(BigDecimal.ZERO) > 0) {
            if (Constants.CHANGE_TYPE_IN.equals(tx.getChangeType())
                    && changeAbs.compareTo(before.multiply(ABNORMAL_IN_RATIO)) > 0) {
                return Constants.ANOMALY_TYPE_ABNORMAL;
            }
            if (!Constants.CHANGE_TYPE_IN.equals(tx.getChangeType())
                    && changeAbs.compareTo(before.multiply(ABNORMAL_OUT_RATIO)) > 0) {
                return Constants.ANOMALY_TYPE_ABNORMAL;
            }
        }

        // 人工调整
        if (Constants.BIZ_TYPE_MANUAL_ADJUST.equals(tx.getBizType())) {
            return Constants.ANOMALY_TYPE_MANUAL_ADJUST;
        }

        return Constants.ANOMALY_TYPE_NORMAL;
    }

    private InventoryTransactionVO convertToVO(InventoryTransaction tx) {
        InventoryTransactionVO vo = new InventoryTransactionVO();
        BeanUtils.copyProperties(tx, vo);

        if (Constants.ITEM_TYPE_MATERIAL.equals(tx.getItemType())) {
            Material material = materialMapper.selectById(tx.getItemId());
            if (material != null) {
                vo.setItemCode(material.getMaterialCode());
                vo.setItemName(material.getMaterialName());
                if (!StringUtils.hasText(vo.getUnit())) {
                    vo.setUnit(material.getUnit());
                }
            }
        } else {
            Product product = productMapper.selectById(tx.getItemId());
            if (product != null) {
                vo.setItemCode(product.getProductCode());
                vo.setItemName(product.getProductName());
                if (!StringUtils.hasText(vo.getUnit())) {
                    vo.setUnit(product.getUnit());
                }
            }
        }

        if (tx.getWarehouseId() != null) {
            Warehouse warehouse = warehouseMapper.selectById(tx.getWarehouseId());
            if (warehouse != null) {
                vo.setWarehouseName(warehouse.getWarehouseName());
            }
        }

        if (tx.getOperatorId() != null) {
            User operator = userMapper.selectById(tx.getOperatorId());
            if (operator != null) {
                vo.setOperatorName(operator.getRealName() != null ? operator.getRealName() : operator.getUsername());
            }
        }

        return vo;
    }
}
