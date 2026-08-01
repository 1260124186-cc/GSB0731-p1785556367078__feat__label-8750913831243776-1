package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.MaterialEntryDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.BatchService;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialEntryServiceImpl extends ServiceImpl<MaterialEntryMapper, MaterialEntry> implements MaterialEntryService {

    private final MaterialMapper materialMapper;
    private final SupplierMapper supplierMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryService inventoryService;
    private final BatchService batchService;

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
        if (queryDTO.getItemId() != null) {
            wrapper.eq(MaterialEntry::getMaterialId, queryDTO.getItemId());
        }
        if (queryDTO.getOperatorId() != null) {
            wrapper.eq(MaterialEntry::getOperatorId, queryDTO.getOperatorId());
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
        Material material = materialMapper.selectById(dto.getMaterialId());
        if (material == null) throw new BusinessException("原料不存在");
        Supplier supplier = supplierMapper.selectById(dto.getSupplierId());
        if (supplier == null) throw new BusinessException("供应商不存在");
        Warehouse warehouse = warehouseMapper.selectById(dto.getWarehouseId());
        if (warehouse == null) throw new BusinessException("仓库不存在");

        MaterialEntry entry = new MaterialEntry();
        BeanUtils.copyProperties(dto, entry);
        entry.setEntryNo(generateEntryNo());
        entry.setTotalAmount(dto.getQuantity().multiply(dto.getUnitPrice()));
        entry.setOperatorId(getCurrentUserId());
        this.save(entry);

        BigDecimal beforeQty = inventoryMapper.sumQuantityByBatchNo(dto.getBatchNo());
        if (beforeQty == null) beforeQty = BigDecimal.ZERO;

        inventoryService.increaseStock(
                Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(), dto.getWarehouseId(),
                dto.getStorageLocation(), dto.getBatchNo(), dto.getQuantity(),
                dto.getUnitPrice(), material.getShelfLifeDays()
        );

        LocalDate productionDate = LocalDate.now();
        LocalDate expiryDate = material.getShelfLifeDays() != null && material.getShelfLifeDays() > 0
                ? productionDate.plusDays(material.getShelfLifeDays()) : null;

        batchService.getOrCreateBatch(
                dto.getBatchNo(), Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(),
                dto.getWarehouseId(), dto.getStorageLocation(),
                Constants.BATCH_SOURCE_MATERIAL_ENTRY, entry.getId(), entry.getEntryNo(),
                dto.getSupplierId(), null,
                dto.getQuantity(), dto.getUnit(), dto.getUnitPrice(),
                productionDate, expiryDate,
                getCurrentUserId(), dto.getRemark()
        );

        batchService.recordTransaction(
                dto.getBatchNo(), Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(),
                dto.getWarehouseId(), dto.getStorageLocation(),
                Constants.TXN_TYPE_MATERIAL_IN, Constants.TXN_DIRECTION_IN,
                dto.getQuantity(), beforeQty, dto.getUnitPrice(),
                Constants.BATCH_SOURCE_MATERIAL_ENTRY, entry.getId(), entry.getEntryNo(),
                getCurrentUserId(), getCurrentUserName(),
                "原料入库：" + entry.getEntryNo()
        );

        inventoryService.triggerRealtimeAlertCheck(
                Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(), dto.getWarehouseId(), dto.getBatchNo());

        log.info("原料入库成功: 单号={}, 原料={}, 数量={}", entry.getEntryNo(), material.getMaterialName(), dto.getQuantity());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(MaterialEntryDTO dto) {
        MaterialEntry oldEntry = this.getById(dto.getId());
        if (oldEntry == null) throw new BusinessException(ResultCode.DATA_NOT_FOUND, "入库记录不存在");

        batchService.reverseTransactionsBySource(
                Constants.BATCH_SOURCE_MATERIAL_ENTRY, oldEntry.getId(),
                getCurrentUserId(), getCurrentUserName(), "修改入库单冲正");

        inventoryService.decreaseStock(
                Constants.ITEM_TYPE_MATERIAL, oldEntry.getMaterialId(),
                oldEntry.getWarehouseId(), oldEntry.getBatchNo(), oldEntry.getQuantity()
        );

        Material material = materialMapper.selectById(dto.getMaterialId());

        MaterialEntry entry = new MaterialEntry();
        BeanUtils.copyProperties(dto, entry);
        entry.setEntryNo(oldEntry.getEntryNo());
        entry.setTotalAmount(dto.getQuantity().multiply(dto.getUnitPrice()));
        this.updateById(entry);

        BigDecimal beforeQty = inventoryMapper.sumQuantityByBatchNo(dto.getBatchNo());
        if (beforeQty == null) beforeQty = BigDecimal.ZERO;

        inventoryService.increaseStock(
                Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(), dto.getWarehouseId(),
                dto.getStorageLocation(), dto.getBatchNo(), dto.getQuantity(),
                dto.getUnitPrice(), material != null ? material.getShelfLifeDays() : null
        );

        LocalDate productionDate = LocalDate.now();
        LocalDate expiryDate = material != null && material.getShelfLifeDays() != null && material.getShelfLifeDays() > 0
                ? productionDate.plusDays(material.getShelfLifeDays()) : null;

        batchService.getOrCreateBatch(
                dto.getBatchNo(), Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(),
                dto.getWarehouseId(), dto.getStorageLocation(),
                Constants.BATCH_SOURCE_MATERIAL_ENTRY, entry.getId(), entry.getEntryNo(),
                dto.getSupplierId(), null,
                dto.getQuantity(), dto.getUnit(), dto.getUnitPrice(),
                productionDate, expiryDate,
                getCurrentUserId(), dto.getRemark()
        );

        batchService.recordTransaction(
                dto.getBatchNo(), Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(),
                dto.getWarehouseId(), dto.getStorageLocation(),
                Constants.TXN_TYPE_MATERIAL_IN, Constants.TXN_DIRECTION_IN,
                dto.getQuantity(), beforeQty, dto.getUnitPrice(),
                Constants.BATCH_SOURCE_MATERIAL_ENTRY, entry.getId(), entry.getEntryNo(),
                getCurrentUserId(), getCurrentUserName(),
                "原料入库修改：" + entry.getEntryNo()
        );

        inventoryService.triggerRealtimeAlertCheck(
                Constants.ITEM_TYPE_MATERIAL, dto.getMaterialId(), dto.getWarehouseId(), dto.getBatchNo());

        log.info("原料入库更新成功: 单号={}", entry.getEntryNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        MaterialEntry entry = this.getById(id);
        if (entry == null) throw new BusinessException(ResultCode.DATA_NOT_FOUND, "入库记录不存在");

        batchService.reverseTransactionsBySource(
                Constants.BATCH_SOURCE_MATERIAL_ENTRY, entry.getId(),
                getCurrentUserId(), getCurrentUserName(), "删除入库单冲正");

        inventoryService.decreaseStock(
                Constants.ITEM_TYPE_MATERIAL, entry.getMaterialId(),
                entry.getWarehouseId(), entry.getBatchNo(), entry.getQuantity()
        );

        this.removeById(id);

        inventoryService.triggerRealtimeAlertCheck(
                Constants.ITEM_TYPE_MATERIAL, entry.getMaterialId(), entry.getWarehouseId(), entry.getBatchNo());

        log.info("原料入库删除成功: 单号={}", entry.getEntryNo());
    }

    @Override
    public String generateEntryNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = Constants.ENTRY_NO_PREFIX + dateStr;
        long count = this.count(
                new LambdaQueryWrapper<MaterialEntry>()
                        .likeRight(MaterialEntry::getEntryNo, prefix)
        );
        return prefix + String.format("%04d", count + 1);
    }

    private MaterialEntryVO convertToVO(MaterialEntry entry) {
        MaterialEntryVO vo = new MaterialEntryVO();
        BeanUtils.copyProperties(entry, vo);

        Material material = materialMapper.selectById(entry.getMaterialId());
        if (material != null) {
            vo.setMaterialCode(material.getMaterialCode());
            vo.setMaterialName(material.getMaterialName());
        }
        Supplier supplier = supplierMapper.selectById(entry.getSupplierId());
        if (supplier != null) vo.setSupplierName(supplier.getSupplierName());
        Warehouse warehouse = warehouseMapper.selectById(entry.getWarehouseId());
        if (warehouse != null) vo.setWarehouseName(warehouse.getWarehouseName());

        return vo;
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            return ((SecurityUser) authentication.getPrincipal()).getId();
        }
        return null;
    }

    private String getCurrentUserName() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            return ((SecurityUser) authentication.getPrincipal()).getRealName();
        }
        return null;
    }
}
