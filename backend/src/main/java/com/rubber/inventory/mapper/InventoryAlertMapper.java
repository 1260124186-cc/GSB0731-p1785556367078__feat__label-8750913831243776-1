package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryAlert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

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

    /**
     * 按级别统计未处理预警
     */
    @Select("SELECT alert_level as alertLevel, COUNT(*) as count FROM biz_inventory_alert " +
            "WHERE is_handled = 0 AND deleted = 0 GROUP BY alert_level")
    List<Map<String, Object>> countUnhandledByLevel();

    /**
     * 按类型统计未处理预警
     */
    @Select("SELECT alert_type as alertType, COUNT(*) as count FROM biz_inventory_alert " +
            "WHERE is_handled = 0 AND deleted = 0 GROUP BY alert_type")
    List<Map<String, Object>> countUnhandledByType();

    /**
     * 查询某物料/批次是否已存在未处理的指定类型预警
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM biz_inventory_alert " +
            "WHERE item_type = #{itemType} AND item_id = #{itemId} " +
            "AND alert_type = #{alertType} AND is_handled = 0 AND deleted = 0 " +
            "<if test='batchNo != null'>AND batch_no = #{batchNo}</if> " +
            "<if test='batchNo == null'>AND batch_no IS NULL</if>" +
            "</script>")
    long countExistingUnhandled(@Param("itemType") String itemType,
                                @Param("itemId") Long itemId,
                                @Param("alertType") String alertType,
                                @Param("batchNo") String batchNo);
}
