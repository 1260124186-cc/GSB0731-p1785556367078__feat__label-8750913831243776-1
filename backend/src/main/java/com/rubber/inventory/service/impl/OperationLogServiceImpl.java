package com.rubber.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.OperationLogEntity;
import com.rubber.inventory.mapper.OperationLogMapper;
import com.rubber.inventory.service.OperationLogService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 操作日志Service实现
 */
@Service
public class OperationLogServiceImpl extends ServiceImpl<OperationLogMapper, OperationLogEntity> implements OperationLogService {

    @Override
    public PageResult<OperationLogEntity> page(QueryDTO queryDTO) {
        Page<OperationLogEntity> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());

        LambdaQueryWrapper<OperationLogEntity> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(OperationLogEntity::getModule, queryDTO.getKeyword())
                    .or()
                    .like(OperationLogEntity::getOperation, queryDTO.getKeyword());
        }
        wrapper.orderByDesc(OperationLogEntity::getCreateTime);

        return PageResult.of(this.page(page, wrapper));
    }
}
