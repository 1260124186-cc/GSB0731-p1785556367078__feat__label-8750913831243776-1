package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.OperationLogEntity;

/**
 * 操作日志Service接口
 */
public interface OperationLogService extends IService<OperationLogEntity> {

    /**
     * 分页查询操作日志
     */
    PageResult<OperationLogEntity> page(QueryDTO queryDTO);
}
