package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.Inventory;
import com.rubber.inventory.entity.InventoryCheck;
import com.rubber.inventory.entity.InventoryCheckDetail;
import com.rubber.inventory.mapper.InventoryCheckDetailMapper;
import com.rubber.inventory.mapper.InventoryCheckMapper;
import com.rubber.inventory.mapper.InventoryMapper;
import com.rubber.inventory.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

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
        check.setCheckStatus("IN_PROGRESS");
        check.setOperatorId(user != null ? user.getId() : null);
        inventoryCheckMapper.insert(check);

        // 自动生成盘点明细
        List<Inventory> inventories = inventoryMapper.selectList(
            new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getWarehouseId, check.getWarehouseId())
                .eq(Inventory::getDeleted, 0)
                .gt(Inventory::getQuantity, 0)
        );
        for (Inventory inv : inventories) {
            InventoryCheckDetail detail = new InventoryCheckDetail();
            detail.setCheckId(check.getId());
            detail.setInventoryId(inv.getId());
            detail.setItemType(inv.getItemType());
            detail.setItemId(inv.getItemId());
            detail.setBatchNo(inv.getBatchNo());
            detail.setBookQuantity(inv.getQuantity());
            detail.setActualQuantity(inv.getQuantity());
            detail.setDifferenceQuantity(java.math.BigDecimal.ZERO);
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
    public Result<Void> complete(@PathVariable Long id) {
        InventoryCheck check = inventoryCheckMapper.selectById(id);
        if (check != null) {
            check.setCheckStatus("COMPLETED");
            inventoryCheckMapper.updateById(check);
        }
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
    public Result<Void> saveDetails(@PathVariable Long id, @RequestBody List<InventoryCheckDetail> details) {
        for (InventoryCheckDetail detail : details) {
            if (detail.getId() != null) {
                inventoryCheckDetailMapper.updateById(detail);
            }
        }
        return Result.success();
    }
}
