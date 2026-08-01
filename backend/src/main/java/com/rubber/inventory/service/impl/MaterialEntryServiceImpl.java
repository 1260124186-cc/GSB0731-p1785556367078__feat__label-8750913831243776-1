package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.MaterialEntryDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.StockChangeContext;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.MaterialEntryService;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.vo.MaterialEntryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 原料入库Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialEntryServiceImpl extends ServiceImpl<MaterialEntryMapper, MaterialEntry> implements MaterialEntryService {

    private final MaterialMapper materialMapper;
    private final SupplierMapper supplierMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryService inventoryService;

    @Override
    public PageResult<MaterialEntryVO> page(QueryDTO queryDTO) {
        Page<MaterialEntry> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<MaterialEntry> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(MaterialEntry::getEntryNo, queryDTO.getKeyword())
                    .or()
                    .like(MaterialEntry::getBatchNo, queryDTO.getKeyword());
        }
        if (queryDTO.getSupplierId() != null) {
            wrapper.eq(MaterialEntry::getSupplierId, queryDTO.getSupplierId());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(MaterialEntry::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (queryDTO.getStartDate() != null) {
            wrapper.ge(MaterialEntry::getEntryDate, queryDTO.getStartDate());
        }
        if (queryDTO.getEndDate() != null) {
            wrapper.le(MaterialEntry::getEntryDate, queryDTO.getEndDate());
        }

        wrapper.eq(MaterialEntry::getDeleted, 0)
                .orderByDesc(MaterialEntry::getCreateTime);

        Page<MaterialEntry> result = this.page(page, wrapper);

        List<MaterialEntryVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public MaterialEntryVO getDetail(Long id) {
        MaterialEntry entry = this.getById(id);
        if (entry == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "入库记录不存在");
        }
        return convertToVO(entry);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(MaterialEntryDTO dto) {
        // 校验原料
        Material material = materialMapper.selectById(dto.getMaterialId());
        if (material == null) {
            throw new BusinessException("原料不存在");
        }

        // 校验供应商
        Supplier supplier = supplierMapper.selectById(dto.getSupplierId());
        if (supplier == null) {
            throw new BusinessException("供应商不存在");
        }

        // 校验仓库
        Warehouse warehouse = warehouseMapper.selectById(dto.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessException("仓库不存在");
        }

        MaterialEntry entry = new MaterialEntry();
        BeanUtils.copyProperties(dto, entry);

        // 生成入库单号
        entry.setEntryNo(generateEntryNo());

        // 计算总金额
        BigDecimal totalAmount = dto.getQuantity().multiply(dto.getUnitPrice());
        entry.setTotalAmount(totalAmount);

        // 设置操作人
        Long operatorId = getCurrentUserId();
        entry.setOperatorId(operatorId);

        this.save(entry);

        // 更新库存（带业务上下文，记录异动流水与批次档案）
        inventoryService.increaseStock(
                Constants.ITEM_TYPE_MATERIAL,
                dto.getMaterialId(),
                dto.getWarehouseId(),
                dto.getStorageLocation(),
                dto.getBatchNo(),
                dto.getQuantity(),
                dto.getUnitPrice(),
                material.getShelfLifeDays(),
                StockChangeContext.of(Constants.MOVEMENT_BIZ_INBOUND, "MATERIAL_ENTRY",
                        entry.getId(), entry.getEntryNo(), operatorId, dto.getSupplierId(), dto.getRemark())
        );

        log.info("原料入库成功: 单号={}, 原料={}, 数量={}", entry.getEntryNo(), material.getMaterialName(), dto.getQuantity());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(MaterialEntryDTO dto) {
        MaterialEntry oldEntry = this.getById(dto.getId());
        if (oldEntry == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "入库记录不存在");
        }

        // 先回滚原有库存
        Long operatorId = getCurrentUserId();
        inventoryService.decreaseStock(
                Constants.ITEM_TYPE_MATERIAL,
                oldEntry.getMaterialId(),
                oldEntry.getWarehouseId(),
                oldEntry.getBatchNo(),
                oldEntry.getQuantity(),
                StockChangeContext.of(Constants.MOVEMENT_BIZ_INBOUND, "MATERIAL_ENTRY",
                        oldEntry.getId(), oldEntry.getEntryNo(), operatorId, "修改入库单回滚")
        );

        // 更新入库记录
        MaterialEntry entry = new MaterialEntry();
        BeanUtils.copyProperties(dto, entry);
        entry.setEntryNo(oldEntry.getEntryNo());

        BigDecimal totalAmount = dto.getQuantity().multiply(dto.getUnitPrice());
        entry.setTotalAmount(totalAmount);
        entry.setOperatorId(operatorId);

        this.updateById(entry);

        // 获取原料信息
        Material material = materialMapper.selectById(dto.getMaterialId());

        // 重新增加库存
        inventoryService.increaseStock(
                Constants.ITEM_TYPE_MATERIAL,
                dto.getMaterialId(),
                dto.getWarehouseId(),
                dto.getStorageLocation(),
                dto.getBatchNo(),
                dto.getQuantity(),
                dto.getUnitPrice(),
                material != null ? material.getShelfLifeDays() : null,
                StockChangeContext.of(Constants.MOVEMENT_BIZ_INBOUND, "MATERIAL_ENTRY",
                        entry.getId(), entry.getEntryNo(), operatorId, dto.getSupplierId(), dto.getRemark())
        );

        log.info("原料入库更新成功: 单号={}", entry.getEntryNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        MaterialEntry entry = this.getById(id);
        if (entry == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "入库记录不存在");
        }

        // 回滚库存
        inventoryService.decreaseStock(
                Constants.ITEM_TYPE_MATERIAL,
                entry.getMaterialId(),
                entry.getWarehouseId(),
                entry.getBatchNo(),
                entry.getQuantity(),
                StockChangeContext.of(Constants.MOVEMENT_BIZ_INBOUND, "MATERIAL_ENTRY",
                        entry.getId(), entry.getEntryNo(), getCurrentUserId(), "删除入库单回滚")
        );

        this.removeById(id);

        log.info("原料入库删除成功: 单号={}", entry.getEntryNo());
    }

    @Override
    public String generateEntryNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = Constants.ENTRY_NO_PREFIX + dateStr;

        // 查询今日最大单号
        long count = this.count(
                new LambdaQueryWrapper<MaterialEntry>()
                        .likeRight(MaterialEntry::getEntryNo, prefix)
        );

        return prefix + String.format("%04d", count + 1);
    }

    private MaterialEntryVO convertToVO(MaterialEntry entry) {
        MaterialEntryVO vo = new MaterialEntryVO();
        BeanUtils.copyProperties(entry, vo);

        // 获取原料名称
        Material material = materialMapper.selectById(entry.getMaterialId());
        if (material != null) {
            vo.setMaterialCode(material.getMaterialCode());
            vo.setMaterialName(material.getMaterialName());
        }

        // 获取供应商名称
        Supplier supplier = supplierMapper.selectById(entry.getSupplierId());
        if (supplier != null) {
            vo.setSupplierName(supplier.getSupplierName());
        }

        // 获取仓库名称
        Warehouse warehouse = warehouseMapper.selectById(entry.getWarehouseId());
        if (warehouse != null) {
            vo.setWarehouseName(warehouse.getWarehouseName());
        }

        return vo;
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            return ((SecurityUser) authentication.getPrincipal()).getId();
        }
        return null;
    }
}
