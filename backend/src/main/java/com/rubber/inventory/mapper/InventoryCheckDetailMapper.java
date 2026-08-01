package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryCheckDetail;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存盘点明细Mapper
 */
@Mapper
public interface InventoryCheckDetailMapper extends BaseMapper<InventoryCheckDetail> {
}
