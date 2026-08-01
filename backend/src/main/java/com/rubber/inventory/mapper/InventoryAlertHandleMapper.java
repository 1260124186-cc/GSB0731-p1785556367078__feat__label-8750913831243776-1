package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryAlertHandle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface InventoryAlertHandleMapper extends BaseMapper<InventoryAlertHandle> {

    @Select("SELECT h.*, u.real_name as handlerName " +
            "FROM biz_inventory_alert_handle h " +
            "LEFT JOIN sys_user u ON h.handler_id = u.id " +
            "WHERE h.deleted = 0 AND h.alert_id = #{alertId} " +
            "ORDER BY h.handle_time ASC")
    List<Map<String, Object>> selectByAlertId(@Param("alertId") Long alertId);
}
