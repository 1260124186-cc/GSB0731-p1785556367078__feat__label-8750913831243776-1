package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.Constants;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.InventoryCheckDetailMapper;
import com.rubber.inventory.mapper.InventoryCheckMapper;
import com.rubber.inventory.mapper.InventoryMapper;
import com.rubber.inventory.security.SecurityUser;
import com.rubber.inventory.service.BatchService;
import com.rubber.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/inventory-checks")
@RequiredArgsConstructor
public class InventoryCheckController {

    private final InventoryCheckMapper inventoryCheckMapper;
    private final InventoryCheckDetailMapper inventoryCheckDetailMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryService inventoryService;
    private final BatchService batchService;

    @GetMapping
    public Result<PageResult<InventoryCheck>> page(QueryDTO queryDTO,
                                                    @RequestParam(required = false) Long warehouseId,
                                                    @RequestParam(required = false) String checkStatus) {
        Page<InventoryCheck> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<InventoryCheck> wrapper = new LambdaQueryWrapper<>();
        if (warehouseId != null) {
            wrapper.eq(InventoryCheck::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(checkStatus)) {
            wrapper.eq(InventoryCheck::getCheckStatus, checkStatus);
        }
        wrapper.eq(InventoryCheck::getDeleted, 0).orderByDesc(InventoryCheck::getCreateTime);
        return Result.success(PageResult.of(inventoryCheckMapper.selectPage(page, wrapper)));
    }

    @PostMapping
    @OperationLog(module = "库存管理", operation = "新建盘点")
    public Result<Void> create(@RequestBody InventoryCheck check, @AuthenticationPrincipal SecurityUser user) {
        check.setCheckNo("PD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        check.setCheckStatus(Constants.CHECK_STATUS_IN_PROGRESS);
        check.setOperatorId(user != null ? user.getId() : null);
        inventoryCheckMapper.insert(check);

        List<Inventory> inventories = inventoryMapper.selectList(
            new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getWarehouseId, check.getWarehouseId())
                .eq(Inventory::getDeleted, 0)
                .gt(Inventory::getQuantity, BigDecimal.ZERO)
        );
        for (Inventory inv : inventories) {
            InventoryCheckDetail detail = new InventoryCheckDetail();
            detail.setCheckId(check.getId());
            detail.setInventoryId(inv.getId());
            detail.setItemType(inv.getItemType());
            detail.setItemId(inv.getItemId());
            detail.setBatchNo(inv.getBatchNo());
            detail.setStorageLocation(inv.getStorageLocation());
            detail.setBookQuantity(inv.getQuantity());
            detail.setActualQuantity(inv.getQuantity());
            detail.setDifferenceQuantity(BigDecimal.ZERO);
            inventoryCheckDetailMapper.insert(detail);
        }
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @OperationLog(module = "库存管理", operation = "删除盘点")
    public Result<Void> delete(@PathVariable Long id) {
        inventoryCheckMapper.deleteById(id);
        inventoryCheckDetailMapper.delete(new LambdaQueryWrapper<InventoryCheckDetail>().eq(InventoryCheckDetail::getCheckId, id));
        return Result.success();
    }

    @PutMapping("/{id}/complete")
    @OperationLog(module = "库存管理", operation = "完成盘点")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> complete(@PathVariable Long id, @AuthenticationPrincipal SecurityUser user) {
        InventoryCheck check = inventoryCheckMapper.selectById(id);
        if (check == null) return Result.fail("盘点单不存在");

        List<InventoryCheckDetail> details = inventoryCheckDetailMapper.selectList(
            new LambdaQueryWrapper<InventoryCheckDetail>()
                .eq(InventoryCheckDetail::getCheckId, id)
                .eq(InventoryCheckDetail::getDeleted, 0)
        );

        String operatorName = user != null ? user.getRealName() : "系统";
        Long operatorId = user != null ? user.getId() : null;

        for (InventoryCheckDetail detail : details) {
            BigDecimal difference = detail.getDifferenceQuantity();
            if (difference == null || difference.compareTo(BigDecimal.ZERO) == 0) continue;

            Inventory inventory = inventoryMapper.selectById(detail.getInventoryId());
            if (inventory == null) continue;

            if (difference.compareTo(BigDecimal.ZERO) > 0) {
                inventory.setQuantity(inventory.getQuantity().add(difference));
                inventoryMapper.updateById(inventory);

                batchService.getOrCreateBatch(
                        detail.getBatchNo(), detail.getItemType(), detail.getItemId(),
                        check.getWarehouseId(), detail.getStorageLocation(),
                        Constants.BATCH_SOURCE_INVENTORY_CHECK, check.getId(), check.getCheckNo(),
                        null, null, null, "公斤", inventory.getAvgCost(),
                        null, null, operatorId, "盘点盘盈"
                );
                batchService.recordTransaction(
                        detail.getBatchNo(), detail.getItemType(), detail.getItemId(),
                        check.getWarehouseId(), detail.getStorageLocation(),
                        Constants.TXN_TYPE_CHECK, Constants.TXN_DIRECTION_IN,
                        difference, inventory.getQuantity().subtract(difference),
                        inventory.getAvgCost(),
                        Constants.BATCH_SOURCE_INVENTORY_CHECK, check.getId(), check.getCheckNo(),
                        operatorId, operatorName,
                        "盘点盘盈：" + check.getCheckNo()
                );
            } else {
                BigDecimal absDiff = difference.abs();
                inventory.setQuantity(inventory.getQuantity().subtract(absDiff));
                inventoryMapper.updateById(inventory);

                batchService.getOrCreateBatch(
                        detail.getBatchNo(), detail.getItemType(), detail.getItemId(),
                        check.getWarehouseId(), detail.getStorageLocation(),
                        Constants.BATCH_SOURCE_INVENTORY_CHECK, check.getId(), check.getCheckNo(),
                        null, null, null, "公斤", inventory.getAvgCost(),
                        null, null, operatorId, "盘点盘亏"
                );
                batchService.recordTransaction(
                        detail.getBatchNo(), detail.getItemType(), detail.getItemId(),
                        check.getWarehouseId(), detail.getStorageLocation(),
                        Constants.TXN_TYPE_CHECK, Constants.TXN_DIRECTION_OUT,
                        absDiff, inventory.getQuantity().add(absDiff),
                        inventory.getAvgCost(),
                        Constants.BATCH_SOURCE_INVENTORY_CHECK, check.getId(), check.getCheckNo(),
                        operatorId, operatorName,
                        "盘点盘亏：" + check.getCheckNo()
                );
            }
        }

        check.setCheckStatus(Constants.CHECK_STATUS_COMPLETED);
        inventoryCheckMapper.updateById(check);
        return Result.success();
    }

    @GetMapping("/{id}/details")
    public Result<List<InventoryCheckDetail>> getDetails(@PathVariable Long id) {
        return Result.success(inventoryCheckDetailMapper.selectList(
            new LambdaQueryWrapper<InventoryCheckDetail>()
                .eq(InventoryCheckDetail::getCheckId, id)
                .eq(InventoryCheckDetail::getDeleted, 0)
        ));
    }

    @PutMapping("/{id}/details")
    @OperationLog(module = "库存管理", operation = "保存盘点明细")
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> saveDetails(@PathVariable Long id, @RequestBody List<InventoryCheckDetail> details) {
        for (InventoryCheckDetail detail : details) {
            if (detail.getId() != null) {
                if (detail.getBookQuantity() != null && detail.getActualQuantity() != null) {
                    detail.setDifferenceQuantity(detail.getActualQuantity().subtract(detail.getBookQuantity()));
                }
                inventoryCheckDetailMapper.updateById(detail);
            }
        }
        return Result.success();
    }
}
