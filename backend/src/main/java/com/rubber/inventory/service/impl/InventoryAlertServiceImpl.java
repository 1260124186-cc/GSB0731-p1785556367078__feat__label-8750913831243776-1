package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.InventoryAlert;
import com.rubber.inventory.entity.InventoryAlertRecord;
import com.rubber.inventory.entity.Material;
import com.rubber.inventory.entity.Product;
import com.rubber.inventory.entity.User;
import com.rubber.inventory.entity.Warehouse;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.InventoryAlertMapper;
import com.rubber.inventory.mapper.InventoryAlertRecordMapper;
import com.rubber.inventory.mapper.MaterialMapper;
import com.rubber.inventory.mapper.ProductMapper;
import com.rubber.inventory.mapper.UserMapper;
import com.rubber.inventory.mapper.WarehouseMapper;
import com.rubber.inventory.service.InventoryAlertService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.InventoryAlertRecordVO;
import com.rubber.inventory.vo.InventoryAlertVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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

    private final InventoryAlertRecordMapper inventoryAlertRecordMapper;
    private final MaterialMapper materialMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryService inventoryService;

    @Override
    public PageResult<InventoryAlertVO> page(QueryDTO queryDTO, String alertType, Integer isHandled,
                                             String alertLevel, String alertSource) {
        Page<InventoryAlert> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryAlert> wrapper = buildWrapper(alertType, isHandled, alertLevel, alertSource, queryDTO.getWarehouseId());
        wrapper.orderByDesc(InventoryAlert::getAlertTime);

        Page<InventoryAlert> result = this.page(page, wrapper);
        List<InventoryAlertVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public List<InventoryAlertVO> listForExport(QueryDTO queryDTO, String alertType, Integer isHandled,
                                                String alertLevel, String alertSource) {
        LambdaQueryWrapper<InventoryAlert> wrapper = buildWrapper(alertType, isHandled, alertLevel, alertSource, queryDTO.getWarehouseId());
        wrapper.orderByDesc(InventoryAlert::getAlertTime).last("LIMIT 5000");
        return this.list(wrapper).stream().map(this::convertToVO).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, String handleRemark, Long handlerId) {
        InventoryAlert alert = this.getById(id);
        if (alert == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "预警记录不存在");
        }
        if (alert.getIsHandled() != null && alert.getIsHandled() == 1) {
            throw new BusinessException("该预警已处理，请勿重复操作");
        }

        LocalDateTime now = LocalDateTime.now();
        alert.setIsHandled(1);
        alert.setHandlerId(handlerId);
        alert.setHandleTime(now);
        alert.setHandleRemark(handleRemark);
        this.updateById(alert);

        // 写入处理记录
        InventoryAlertRecord record = new InventoryAlertRecord();
        record.setAlertId(id);
        record.setHandlerId(handlerId);
        record.setHandleRemark(handleRemark);
        record.setHandleTime(now);
        inventoryAlertRecordMapper.insert(record);

        log.info("库存预警处理完成: alertId={}, handlerId={}", id, handlerId);
    }

    @Override
    public List<InventoryAlertRecordVO> listRecords(Long alertId) {
        List<InventoryAlertRecord> records = inventoryAlertRecordMapper.selectList(
                new LambdaQueryWrapper<InventoryAlertRecord>()
                        .eq(InventoryAlertRecord::getAlertId, alertId)
                        .eq(InventoryAlertRecord::getDeleted, 0)
                        .orderByDesc(InventoryAlertRecord::getHandleTime)
        );
        return records.stream().map(record -> {
            InventoryAlertRecordVO vo = new InventoryAlertRecordVO();
            BeanUtils.copyProperties(record, vo);
            if (record.getHandlerId() != null) {
                User handler = userMapper.selectById(record.getHandlerId());
                if (handler != null) {
                    vo.setHandlerName(handler.getRealName() != null ? handler.getRealName() : handler.getUsername());
                }
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public void triggerCheck() {
        inventoryService.checkInventoryAlerts(Constants.ALERT_SOURCE_MANUAL);
    }

    private LambdaQueryWrapper<InventoryAlert> buildWrapper(String alertType, Integer isHandled,
                                                            String alertLevel, String alertSource, Long warehouseId) {
        LambdaQueryWrapper<InventoryAlert> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(alertType)) {
            wrapper.eq(InventoryAlert::getAlertType, alertType);
        }
        if (isHandled != null) {
            wrapper.eq(InventoryAlert::getIsHandled, isHandled);
        }
        if (StringUtils.hasText(alertLevel)) {
            wrapper.eq(InventoryAlert::getAlertLevel, alertLevel);
        }
        if (StringUtils.hasText(alertSource)) {
            wrapper.eq(InventoryAlert::getAlertSource, alertSource);
        }
        if (warehouseId != null) {
            wrapper.eq(InventoryAlert::getWarehouseId, warehouseId);
        }
        wrapper.eq(InventoryAlert::getDeleted, 0);
        return wrapper;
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
}
