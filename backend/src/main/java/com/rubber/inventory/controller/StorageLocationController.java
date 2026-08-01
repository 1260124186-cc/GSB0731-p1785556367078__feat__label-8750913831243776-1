package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.StorageLocation;
import com.rubber.inventory.entity.Warehouse;
import com.rubber.inventory.mapper.StorageLocationMapper;
import com.rubber.inventory.mapper.WarehouseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/storage-locations")
@RequiredArgsConstructor
public class StorageLocationController {

    private final StorageLocationMapper storageLocationMapper;
    private final WarehouseMapper warehouseMapper;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(QueryDTO queryDTO,
                                                         @RequestParam(required = false) Long warehouseId) {
        Page<StorageLocation> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<StorageLocation> wrapper = new LambdaQueryWrapper<>();
        if (warehouseId != null) {
            wrapper.eq(StorageLocation::getWarehouseId, warehouseId);
        }
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(StorageLocation::getLocationCode, queryDTO.getKeyword())
                    .or().like(StorageLocation::getLocationName, queryDTO.getKeyword()));
        }
        wrapper.eq(StorageLocation::getDeleted, 0).orderByDesc(StorageLocation::getCreateTime);

        Page<StorageLocation> result = storageLocationMapper.selectPage(page, wrapper);

        // 获取仓库名称
        List<Long> warehouseIds = result.getRecords().stream()
                .map(StorageLocation::getWarehouseId).distinct().collect(Collectors.toList());
        Map<Long, String> warehouseMap = warehouseIds.isEmpty() ? Map.of() :
                warehouseMapper.selectBatchIds(warehouseIds).stream()
                        .collect(Collectors.toMap(Warehouse::getId, Warehouse::getWarehouseName));

        List<Map<String, Object>> records = result.getRecords().stream().map(loc -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", loc.getId());
            map.put("warehouseId", loc.getWarehouseId());
            map.put("warehouseName", warehouseMap.get(loc.getWarehouseId()));
            map.put("locationCode", loc.getLocationCode());
            map.put("locationName", loc.getLocationName());
            map.put("area", loc.getArea());
            map.put("capacity", loc.getCapacity());
            map.put("status", loc.getStatus());
            map.put("remark", loc.getRemark());
            return map;
        }).collect(Collectors.toList());

        return Result.success(new PageResult<>(result.getCurrent(), result.getSize(), result.getTotal(), records));
    }

    @PostMapping
    @OperationLog(module = "基础数据", operation = "新增库位")
    public Result<Void> create(@RequestBody StorageLocation location) {
        storageLocationMapper.insert(location);
        return Result.success();
    }

    @PutMapping("/{id}")
    @OperationLog(module = "基础数据", operation = "修改库位")
    public Result<Void> update(@PathVariable Long id, @RequestBody StorageLocation location) {
        location.setId(id);
        storageLocationMapper.updateById(location);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @OperationLog(module = "基础数据", operation = "删除库位")
    public Result<Void> delete(@PathVariable Long id) {
        storageLocationMapper.deleteById(id);
        return Result.success();
    }
}
