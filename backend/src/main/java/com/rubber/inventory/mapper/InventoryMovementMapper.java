package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryMovement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 库存异动流水Mapper
 */
@Mapper
public interface InventoryMovementMapper extends BaseMapper<InventoryMovement> {

    /**
     * 异动趋势（按天聚合，区分方向）：用于图表
     */
    @Select("<script>" +
            "SELECT DATE(movement_time) as date, " +
            "SUM(CASE WHEN direction = 'IN' THEN quantity ELSE 0 END) as inQuantity, " +
            "SUM(CASE WHEN direction = 'OUT' THEN quantity ELSE 0 END) as outQuantity, " +
            "SUM(CASE WHEN anomaly_type &lt;&gt; 'NORMAL' THEN 1 ELSE 0 END) as anomalyCount " +
            "FROM biz_inventory_movement " +
            "WHERE deleted = 0 " +
            "<if test='itemType != null and itemType != \"\"'> AND item_type = #{itemType} </if>" +
            "<if test='itemId != null'> AND item_id = #{itemId} </if>" +
            "<if test='warehouseId != null'> AND warehouse_id = #{warehouseId} </if>" +
            "<if test='movementType != null and movementType != \"\"'> AND movement_type = #{movementType} </if>" +
            "<if test='anomalyType != null and anomalyType != \"\"'> AND anomaly_type = #{anomalyType} </if>" +
            "<if test='operatorId != null'> AND operator_id = #{operatorId} </if>" +
            "<if test='startDate != null'> AND movement_time &gt;= #{startDate} </if>" +
            "<if test='endDate != null'> AND movement_time &lt;= #{endDate} </if>" +
            "GROUP BY DATE(movement_time) ORDER BY date ASC" +
            "</script>")
    List<Map<String, Object>> getMovementTrend(@Param("itemType") String itemType,
                                               @Param("itemId") Long itemId,
                                               @Param("warehouseId") Long warehouseId,
                                               @Param("movementType") String movementType,
                                               @Param("anomalyType") String anomalyType,
                                               @Param("operatorId") Long operatorId,
                                               @Param("startDate") String startDate,
                                               @Param("endDate") String endDate);

    /**
     * 异动按业务类型汇总：用于统计卡片/明细
     */
    @Select("<script>" +
            "SELECT movement_type as movementType, direction, " +
            "COUNT(*) as count, SUM(quantity) as totalQuantity, " +
            "SUM(CASE WHEN anomaly_type &lt;&gt; 'NORMAL' THEN 1 ELSE 0 END) as anomalyCount " +
            "FROM biz_inventory_movement " +
            "WHERE deleted = 0 " +
            "<if test='itemType != null and itemType != \"\"'> AND item_type = #{itemType} </if>" +
            "<if test='itemId != null'> AND item_id = #{itemId} </if>" +
            "<if test='warehouseId != null'> AND warehouse_id = #{warehouseId} </if>" +
            "<if test='movementType != null and movementType != \"\"'> AND movement_type = #{movementType} </if>" +
            "<if test='anomalyType != null and anomalyType != \"\"'> AND anomaly_type = #{anomalyType} </if>" +
            "<if test='operatorId != null'> AND operator_id = #{operatorId} </if>" +
            "<if test='startDate != null'> AND movement_time &gt;= #{startDate} </if>" +
            "<if test='endDate != null'> AND movement_time &lt;= #{endDate} </if>" +
            "GROUP BY movement_type, direction" +
            "</script>")
    List<Map<String, Object>> getMovementSummary(@Param("itemType") String itemType,
                                                 @Param("itemId") Long itemId,
                                                 @Param("warehouseId") Long warehouseId,
                                                 @Param("movementType") String movementType,
                                                 @Param("anomalyType") String anomalyType,
                                                 @Param("operatorId") Long operatorId,
                                                 @Param("startDate") String startDate,
                                                 @Param("endDate") String endDate);

    /**
     * 查询异动流水中出现过的操作人（去重），用于操作人筛选下拉
     */
    @Select("SELECT DISTINCT m.operator_id AS operatorId, u.real_name AS operatorName " +
            "FROM biz_inventory_movement m LEFT JOIN sys_user u ON m.operator_id = u.id " +
            "WHERE m.operator_id IS NOT NULL AND m.deleted = 0 " +
            "ORDER BY m.operator_id")
    List<Map<String, Object>> selectDistinctOperators();
}
