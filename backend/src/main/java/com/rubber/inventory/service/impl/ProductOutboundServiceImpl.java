package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.ResultCode;
import com.rubber.inventory.dto.ProductOutboundDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.dto.StockDeductionDetail;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.exception.BusinessException;
import com.rubber.inventory.mapper.*;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.BatchService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductOutboundServiceImpl extends ServiceImpl<ProductOutboundMapper, ProductOutbound> implements ProductOutboundService {

    private final ProductMapper productMapper;
    private final CustomerMapper customerMapper;
    private final WarehouseMapper warehouseMapper;
    private final InventoryMapper inventoryMapper;
    private final ProductOutboundDetailMapper outboundDetailMapper;
    private final InventoryService inventoryService;
    private final BatchService batchService;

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
        if (queryDTO.getItemId() != null) {
            wrapper.eq(ProductOutbound::getProductId, queryDTO.getItemId());
        }
        if (queryDTO.getOperatorId() != null) {
            wrapper.eq(ProductOutbound::getOperatorId, queryDTO.getOperatorId());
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
        Product product = productMapper.selectById(dto.getProductId());
        if (product == null) throw new BusinessException("产品不存在");
        Customer customer = customerMapper.selectById(dto.getCustomerId());
        if (customer == null) throw new BusinessException("客户不存在");
        Warehouse warehouse = warehouseMapper.selectById(dto.getWarehouseId());
        if (warehouse == null) throw new BusinessException("仓库不存在");

        BigDecimal quantityInKg = "吨".equals(dto.getUnit())
                ? dto.getQuantity().multiply(new BigDecimal("1000"))
                : dto.getQuantity();

        String specifiedBatch = StringUtils.hasText(dto.getBatchNo()) ? dto.getBatchNo() : null;
        BigDecimal availableStock = inventoryService.getAvailableStock(
                Constants.ITEM_TYPE_PRODUCT, dto.getProductId(), dto.getWarehouseId(), specifiedBatch);
        if (availableStock.compareTo(quantityInKg) < 0) {
            String msg = availableStock.compareTo(BigDecimal.ZERO) == 0
                    ? "该产品在此仓库无库存"
                    : "库存不足，当前: " + availableStock + ", 需要: " + quantityInKg;
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, msg);
        }

        ProductOutbound outbound = new ProductOutbound();
        BeanUtils.copyProperties(dto, outbound);
        outbound.setOutboundNo(generateOutboundNo());
        outbound.setQuantity(quantityInKg);
        outbound.setUnit("公斤");
        outbound.setTotalAmount(dto.getQuantity().multiply(dto.getUnitPrice()));
        if (!StringUtils.hasText(outbound.getBatchNo()) && specifiedBatch != null) {
            outbound.setBatchNo(specifiedBatch);
        }
        outbound.setOperatorId(getCurrentUserId());
        this.save(outbound);

        List<StockDeductionDetail> deductionDetails = inventoryService.decreaseStockWithDetails(
                Constants.ITEM_TYPE_PRODUCT, dto.getProductId(), dto.getWarehouseId(),
                specifiedBatch, quantityInKg
        );

        List<String> affectedBatches = new ArrayList<>();
        String firstBatchNo = null;
        for (StockDeductionDetail detail : deductionDetails) {
            if (firstBatchNo == null) firstBatchNo = detail.getBatchNo();
            outboundDetailMapper.insert(buildOutboundDetail(outbound, detail));

            batchService.getOrCreateBatch(
                    detail.getBatchNo(), Constants.ITEM_TYPE_PRODUCT, dto.getProductId(),
                    dto.getWarehouseId(), detail.getStorageLocation(),
                    "PRODUCT_OUTBOUND", outbound.getId(), outbound.getOutboundNo(),
                    null, dto.getCustomerId(),
                    null, "公斤", detail.getAvgCost(),
                    null, null,
                    getCurrentUserId(), dto.getRemark()
            );

            batchService.recordTransaction(
                    detail.getBatchNo(), Constants.ITEM_TYPE_PRODUCT, dto.getProductId(),
                    dto.getWarehouseId(), detail.getStorageLocation(),
                    Constants.TXN_TYPE_PRODUCT_OUT, Constants.TXN_DIRECTION_OUT,
                    detail.getDeductedQuantity(), detail.getBeforeQuantity(),
                    dto.getUnitPrice(),
                    "PRODUCT_OUTBOUND", outbound.getId(), outbound.getOutboundNo(),
                    getCurrentUserId(), getCurrentUserName(),
                    "产品出库：" + outbound.getOutboundNo()
            );

            affectedBatches.add(detail.getBatchNo());
        }

        if (!StringUtils.hasText(outbound.getBatchNo()) && firstBatchNo != null) {
            outbound.setBatchNo(firstBatchNo);
            this.updateById(outbound);
        }

        for (String batchNo : affectedBatches) {
            batchService.syncBatchQuantity(batchNo);
        }

        log.info("产品出库成功: 单号={}, FIFO涉及{}个批次", outbound.getOutboundNo(), deductionDetails.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(ProductOutboundDTO dto) {
        ProductOutbound oldOutbound = this.getById(dto.getId());
        if (oldOutbound == null) throw new BusinessException(ResultCode.DATA_NOT_FOUND, "出库记录不存在");

        reverseOutbound(oldOutbound, "修改出库单冲正");

        BigDecimal quantityInKg = "吨".equals(dto.getUnit())
                ? dto.getQuantity().multiply(new BigDecimal("1000"))
                : dto.getQuantity();

        String specifiedBatch = StringUtils.hasText(dto.getBatchNo()) ? dto.getBatchNo() : null;
        BigDecimal availableStock = inventoryService.getAvailableStock(
                Constants.ITEM_TYPE_PRODUCT, dto.getProductId(), dto.getWarehouseId(), specifiedBatch);
        if (availableStock.compareTo(quantityInKg) < 0) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH,
                    "库存不足，当前: " + availableStock + ", 需要: " + quantityInKg);
        }

        ProductOutbound outbound = new ProductOutbound();
        BeanUtils.copyProperties(dto, outbound);
        outbound.setOutboundNo(oldOutbound.getOutboundNo());
        outbound.setQuantity(quantityInKg);
        outbound.setUnit("公斤");
        outbound.setTotalAmount(dto.getQuantity().multiply(dto.getUnitPrice()));
        if (!StringUtils.hasText(outbound.getBatchNo()) && specifiedBatch != null) {
            outbound.setBatchNo(specifiedBatch);
        }
        this.updateById(outbound);

        List<StockDeductionDetail> deductionDetails = inventoryService.decreaseStockWithDetails(
                Constants.ITEM_TYPE_PRODUCT, dto.getProductId(), dto.getWarehouseId(),
                specifiedBatch, quantityInKg
        );

        List<String> affectedBatches = new ArrayList<>();
        String firstBatchNo = null;
        for (StockDeductionDetail detail : deductionDetails) {
            if (firstBatchNo == null) firstBatchNo = detail.getBatchNo();
            outboundDetailMapper.insert(buildOutboundDetail(outbound, detail));

            batchService.recordTransaction(
                    detail.getBatchNo(), Constants.ITEM_TYPE_PRODUCT, dto.getProductId(),
                    dto.getWarehouseId(), detail.getStorageLocation(),
                    Constants.TXN_TYPE_PRODUCT_OUT, Constants.TXN_DIRECTION_OUT,
                    detail.getDeductedQuantity(), detail.getBeforeQuantity(),
                    dto.getUnitPrice(),
                    "PRODUCT_OUTBOUND", outbound.getId(), outbound.getOutboundNo(),
                    getCurrentUserId(), getCurrentUserName(),
                    "产品出库修改：" + outbound.getOutboundNo()
            );
            affectedBatches.add(detail.getBatchNo());
        }

        if (firstBatchNo != null) {
            outbound.setBatchNo(firstBatchNo);
            this.updateById(outbound);
        }

        for (String batchNo : affectedBatches) {
            batchService.syncBatchQuantity(batchNo);
        }

        log.info("产品出库更新成功: 单号={}", outbound.getOutboundNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ProductOutbound outbound = this.getById(id);
        if (outbound == null) throw new BusinessException(ResultCode.DATA_NOT_FOUND, "出库记录不存在");

        reverseOutbound(outbound, "删除出库单冲正");
        this.removeById(id);

        inventoryService.triggerRealtimeAlertCheck(
                Constants.ITEM_TYPE_PRODUCT, outbound.getProductId(),
                outbound.getWarehouseId(), outbound.getBatchNo());

        log.info("产品出库删除成功: 单号={}", outbound.getOutboundNo());
    }

    /**
     * 按拆批明细逐批回滚库存、冲正异动、同步批次数量
     */
    private void reverseOutbound(ProductOutbound outbound, String reason) {
        List<ProductOutboundDetail> details = outboundDetailMapper.selectList(
                new LambdaQueryWrapper<ProductOutboundDetail>()
                        .eq(ProductOutboundDetail::getOutboundId, outbound.getId())
                        .eq(ProductOutboundDetail::getDeleted, 0)
        );

        if (details == null || details.isEmpty()) {
            log.warn("出库单{}无拆批明细，使用主表批次回滚", outbound.getOutboundNo());
            inventoryService.increaseStock(
                    Constants.ITEM_TYPE_PRODUCT, outbound.getProductId(),
                    outbound.getWarehouseId(), outbound.getStorageLocation(),
                    outbound.getBatchNo(), outbound.getQuantity(),
                    outbound.getUnitPrice(), null
            );
            batchService.reverseTransactionsBySource(
                    "PRODUCT_OUTBOUND", outbound.getId(),
                    getCurrentUserId(), getCurrentUserName(), reason);
            batchService.syncBatchQuantity(outbound.getBatchNo());
            return;
        }

        List<String> affectedBatches = new ArrayList<>();
        for (ProductOutboundDetail detail : details) {
            inventoryService.increaseStock(
                    Constants.ITEM_TYPE_PRODUCT, outbound.getProductId(),
                    outbound.getWarehouseId(), detail.getStorageLocation(),
                    detail.getBatchNo(), detail.getDeductedQuantity(),
                    detail.getAvgCost(), null
            );
            affectedBatches.add(detail.getBatchNo());
        }

        batchService.reverseTransactionsBySource(
                "PRODUCT_OUTBOUND", outbound.getId(),
                getCurrentUserId(), getCurrentUserName(), reason);

        for (String batchNo : affectedBatches) {
            batchService.syncBatchQuantity(batchNo);
        }

        outboundDetailMapper.delete(new LambdaQueryWrapper<ProductOutboundDetail>()
                .eq(ProductOutboundDetail::getOutboundId, outbound.getId()));
    }

    private ProductOutboundDetail buildOutboundDetail(ProductOutbound outbound, StockDeductionDetail d) {
        ProductOutboundDetail detail = new ProductOutboundDetail();
        detail.setOutboundId(outbound.getId());
        detail.setOutboundNo(outbound.getOutboundNo());
        detail.setInventoryId(d.getInventoryId());
        detail.setBatchNo(d.getBatchNo());
        detail.setStorageLocation(d.getStorageLocation());
        detail.setBeforeQuantity(d.getBeforeQuantity());
        detail.setDeductedQuantity(d.getDeductedQuantity());
        detail.setAfterQuantity(d.getAfterQuantity());
        detail.setAvgCost(d.getAvgCost());
        return detail;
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

        Product product = productMapper.selectById(outbound.getProductId());
        if (product != null) {
            vo.setProductCode(product.getProductCode());
            vo.setProductName(product.getProductName());
        }
        Customer customer = customerMapper.selectById(outbound.getCustomerId());
        if (customer != null) vo.setCustomerName(customer.getCustomerName());
        Warehouse warehouse = warehouseMapper.selectById(outbound.getWarehouseId());
        if (warehouse != null) vo.setWarehouseName(warehouse.getWarehouseName());

        List<ProductOutboundDetail> details = outboundDetailMapper.selectList(
                new LambdaQueryWrapper<ProductOutboundDetail>()
                        .eq(ProductOutboundDetail::getOutboundId, outbound.getId())
                        .eq(ProductOutboundDetail::getDeleted, 0)
        );
        if (details != null && !details.isEmpty()) {
            vo.setBatchNo(details.stream()
                    .map(ProductOutboundDetail::getBatchNo)
                    .distinct()
                    .collect(Collectors.joining(", ")));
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

    private String getCurrentUserName() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            return ((SecurityUser) authentication.getPrincipal()).getRealName();
        }
        return null;
    }
}
