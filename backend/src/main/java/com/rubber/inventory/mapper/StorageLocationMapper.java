package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.StorageLocation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库位Mapper
 */
@Mapper
public interface StorageLocationMapper extends BaseMapper<StorageLocation> {
}
