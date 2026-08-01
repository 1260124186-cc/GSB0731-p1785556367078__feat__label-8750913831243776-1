package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.ProductOutboundDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.StockChangeContext;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.InventoryService;
import com.rubber.inventory.service.ProductOutboundService;
import com.rubber.inventory.vo.ProductOutboundVO;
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
 * 产品出库Service实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductOutboundServiceImpl extends ServiceImpl<ProductOutboundMapper, ProductOutbound> implements ProductOutboundService {

    private final ProductMapper productMapper;
    private final CustomerMapper customerMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryService inventoryService;

    @Override
    public PageResult<ProductOutboundVO> page(QueryDTO queryDTO) {
        Page<ProductOutbound> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<ProductOutbound> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(ProductOutbound::getOutboundNo, queryDTO.getKeyword())
                    .or()
                    .like(ProductOutbound::getBatchNo, queryDTO.getKeyword());
        }
        if (queryDTO.getCustomerId() != null) {
            wrapper.eq(ProductOutbound::getCustomerId, queryDTO.getCustomerId());
        }
        if (queryDTO.getWarehouseId() != null) {
            wrapper.eq(ProductOutbound::getWarehouseId, queryDTO.getWarehouseId());
        }
        if (queryDTO.getStartDate() != null) {
            wrapper.ge(ProductOutbound::getOutboundDate, queryDTO.getStartDate());
        }
        if (queryDTO.getEndDate() != null) {
            wrapper.le(ProductOutbound::getOutboundDate, queryDTO.getEndDate());
        }

        wrapper.eq(ProductOutbound::getDeleted, 0)
                .orderByDesc(ProductOutbound::getCreateTime);

        Page<ProductOutbound> result = this.page(page, wrapper);

        List<ProductOutboundVO> voList = result.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), voList);
    }

    @Override
    public ProductOutboundVO getDetail(Long id) {
        ProductOutbound outbound = this.getById(id);
        if (outbound == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "出库记录不存在");
        }
        return convertToVO(outbound);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(ProductOutboundDTO dto) {
        // 校验产品
        Product product = productMapper.selectById(dto.getProductId());
        if (product == null) {
            throw new BusinessException("产品不存在");
        }

        // 校验客户
        Customer customer = customerMapper.selectById(dto.getCustomerId());
        if (customer == null) {
            throw new BusinessException("客户不存在");
        }

        // 校验仓库
        Warehouse warehouse = warehouseMapper.selectById(dto.getWarehouseId());
        if (warehouse == null) {
            throw new BusinessException("仓库不存在");
        }

        // 单位转换：如果是吨，转换为公斤
        BigDecimal quantityInKg = dto.getQuantity();
        if ("吨".equals(dto.getUnit())) {
            quantityInKg = dto.getQuantity().multiply(new BigDecimal("1000"));
        }

        // 检查库存是否足够 - 如果没有指定批次号，检查总库存
        BigDecimal availableStock = inventoryService.getAvailableStock(
                Constants.ITEM_TYPE_PRODUCT,
                dto.getProductId(),
                dto.getWarehouseId(),
                null  // 不限制批次号，检查该仓库该产品的总库存
        );
        if (availableStock.compareTo(quantityInKg) < 0) {
            String msg = availableStock.compareTo(BigDecimal.ZERO) == 0
                    ? "该产品在此仓库无库存，请先进行产品入库操作"
                    : "库存不足，当前库存: " + availableStock + " 公斤, 出库数量: " + quantityInKg + " 公斤";
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, msg);
        }

        ProductOutbound outbound = new ProductOutbound();
        BeanUtils.copyProperties(dto, outbound);

        // 生成出库单号
        outbound.setOutboundNo(generateOutboundNo());

        // 存储转换后的数量（公斤）
        outbound.setQuantity(quantityInKg);
        outbound.setUnit("公斤");

        // 计算总金额（基于原始数量和单价）
        BigDecimal totalAmount = dto.getQuantity().multiply(dto.getUnitPrice());
        outbound.setTotalAmount(totalAmount);

        // 设置操作人
        Long operatorId = getCurrentUserId();
        outbound.setOperatorId(operatorId);

        this.save(outbound);

        // 扣减库存（使用转换后的公斤数，带业务上下文记录异动流水与批次档案）
        inventoryService.decreaseStock(
                Constants.ITEM_TYPE_PRODUCT,
                dto.getProductId(),
                dto.getWarehouseId(),
                dto.getBatchNo(),
                quantityInKg,
                StockChangeContext.of(Constants.MOVEMENT_BIZ_OUTBOUND, "PRODUCT_OUTBOUND",
                        outbound.getId(), outbound.getOutboundNo(), operatorId, dto.getRemark())
        );

        log.info("产品出库成功: 单号={}, 产品={}, 数量={} 公斤", outbound.getOutboundNo(), product.getProductName(), quantityInKg);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(ProductOutboundDTO dto) {
        ProductOutbound oldOutbound = this.getById(dto.getId());
        if (oldOutbound == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "出库记录不存在");
        }

        // 先恢复原有库存
        Long operatorId = getCurrentUserId();
        inventoryService.increaseStock(
                Constants.ITEM_TYPE_PRODUCT,
                oldOutbound.getProductId(),
                oldOutbound.getWarehouseId(),
                oldOutbound.getStorageLocation(),
                oldOutbound.getBatchNo(),
                oldOutbound.getQuantity(),
                oldOutbound.getUnitPrice(),
                null,
                StockChangeContext.of(Constants.MOVEMENT_BIZ_OUTBOUND, "PRODUCT_OUTBOUND",
                        oldOutbound.getId(), oldOutbound.getOutboundNo(), operatorId, "修改出库单回滚")
        );

        // 单位转换：如果是吨，转换为公斤
        BigDecimal quantityInKg = dto.getQuantity();
        if ("吨".equals(dto.getUnit())) {
            quantityInKg = dto.getQuantity().multiply(new BigDecimal("1000"));
        }

        // 检查新的库存是否足够
        BigDecimal availableStock = inventoryService.getAvailableStock(
                Constants.ITEM_TYPE_PRODUCT,
                dto.getProductId(),
                dto.getWarehouseId(),
                dto.getBatchNo()
        );
        if (availableStock.compareTo(quantityInKg) < 0) {
            // 回滚库存恢复
            inventoryService.decreaseStock(
                    Constants.ITEM_TYPE_PRODUCT,
                    oldOutbound.getProductId(),
                    oldOutbound.getWarehouseId(),
                    oldOutbound.getBatchNo(),
                    oldOutbound.getQuantity(),
                    StockChangeContext.of(Constants.MOVEMENT_BIZ_OUTBOUND, "PRODUCT_OUTBOUND",
                            oldOutbound.getId(), oldOutbound.getOutboundNo(), operatorId, "修改出库单反回滚")
            );
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "库存不足，当前库存: " + availableStock + " 公斤, 出库数量: " + quantityInKg + " 公斤");
        }

        // 更新出库记录
        ProductOutbound outbound = new ProductOutbound();
        BeanUtils.copyProperties(dto, outbound);
        outbound.setOutboundNo(oldOutbound.getOutboundNo());

        // 存储转换后的数量（公斤）
        outbound.setQuantity(quantityInKg);
        outbound.setUnit("公斤");

        BigDecimal totalAmount = dto.getQuantity().multiply(dto.getUnitPrice());
        outbound.setTotalAmount(totalAmount);
        outbound.setOperatorId(operatorId);

        this.updateById(outbound);

        // 扣减新的库存（使用转换后的公斤数）
        inventoryService.decreaseStock(
                Constants.ITEM_TYPE_PRODUCT,
                dto.getProductId(),
                dto.getWarehouseId(),
                dto.getBatchNo(),
                quantityInKg,
                StockChangeContext.of(Constants.MOVEMENT_BIZ_OUTBOUND, "PRODUCT_OUTBOUND",
                        outbound.getId(), outbound.getOutboundNo(), operatorId, dto.getRemark())
        );

        log.info("产品出库更新成功: 单号={}", outbound.getOutboundNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ProductOutbound outbound = this.getById(id);
        if (outbound == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "出库记录不存在");
        }

        // 恢复库存
        inventoryService.increaseStock(
                Constants.ITEM_TYPE_PRODUCT,
                outbound.getProductId(),
                outbound.getWarehouseId(),
                outbound.getStorageLocation(),
                outbound.getBatchNo(),
                outbound.getQuantity(),
                outbound.getUnitPrice(),
                null,
                StockChangeContext.of(Constants.MOVEMENT_BIZ_OUTBOUND, "PRODUCT_OUTBOUND",
                        outbound.getId(), outbound.getOutboundNo(), getCurrentUserId(), "删除出库单反冲")
        );

        this.removeById(id);

        log.info("产品出库删除成功: 单号={}", outbound.getOutboundNo());
    }

    @Override
    public String generateOutboundNo() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = Constants.OUTBOUND_NO_PREFIX + dateStr;

        long count = this.count(
                new LambdaQueryWrapper<ProductOutbound>()
                        .likeRight(ProductOutbound::getOutboundNo, prefix)
        );

        return prefix + String.format("%04d", count + 1);
    }

    private ProductOutboundVO convertToVO(ProductOutbound outbound) {
        ProductOutboundVO vo = new ProductOutboundVO();
        BeanUtils.copyProperties(outbound, vo);

        // 获取产品名称
        Product product = productMapper.selectById(outbound.getProductId());
        if (product != null) {
            vo.setProductCode(product.getProductCode());
            vo.setProductName(product.getProductName());
        }

        // 获取客户名称
        Customer customer = customerMapper.selectById(outbound.getCustomerId());
        if (customer != null) {
            vo.setCustomerName(customer.getCustomerName());
        }

        // 获取仓库名称
        Warehouse warehouse = warehouseMapper.selectById(outbound.getWarehouseId());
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
