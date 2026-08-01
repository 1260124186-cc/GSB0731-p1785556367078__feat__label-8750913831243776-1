package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryAlert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 库存预警Mapper
 */
@Mapper
public interface InventoryAlertMapper extends BaseMapper<InventoryAlert> {

    /**
     * 统计未处理预警数量
     */
    @Select("SELECT COUNT(*) FROM biz_inventory_alert WHERE is_handled = 0 AND deleted = 0")
    int countUnhandled();
}
