package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.OperationLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志Mapper
 */
@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLogEntity> {
}
