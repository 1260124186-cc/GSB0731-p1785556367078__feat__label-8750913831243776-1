package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.Material;
import org.apache.ibatis.annotations.Mapper;

/**
 * 原料Mapper
 */
@Mapper
public interface MaterialMapper extends BaseMapper<Material> {
}
