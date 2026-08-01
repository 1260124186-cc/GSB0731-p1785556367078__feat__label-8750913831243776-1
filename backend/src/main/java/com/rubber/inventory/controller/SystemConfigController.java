package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.SystemConfig;
import com.rubber.inventory.mapper.SystemConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system-configs")
@RequiredArgsConstructor
public class SystemConfigController {

    private final SystemConfigMapper systemConfigMapper;

    @GetMapping
    public Result<PageResult<SystemConfig>> page(QueryDTO queryDTO) {
        Page<SystemConfig> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<SystemConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SystemConfig::getDeleted, 0).orderByAsc(SystemConfig::getConfigKey);
        return Result.success(PageResult.of(systemConfigMapper.selectPage(page, wrapper)));
    }

    @PostMapping
    @OperationLog(module = "系统管理", operation = "新增系统配置")
    public Result<Void> create(@RequestBody SystemConfig config) {
        systemConfigMapper.insert(config);
        return Result.success();
    }

    @PutMapping("/{id}")
    @OperationLog(module = "系统管理", operation = "修改系统配置")
    public Result<Void> update(@PathVariable Long id, @RequestBody SystemConfig config) {
        config.setId(id);
        systemConfigMapper.updateById(config);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @OperationLog(module = "系统管理", operation = "删除系统配置")
    public Result<Void> delete(@PathVariable Long id) {
        systemConfigMapper.deleteById(id);
        return Result.success();
    }
}
