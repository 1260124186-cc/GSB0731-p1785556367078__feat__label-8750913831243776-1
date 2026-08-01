package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryTransaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 库存异动Mapper
 */
@Mapper
public interface InventoryTransactionMapper extends BaseMapper<InventoryTransaction> {

    /**
     * 库存异动分析报表（按物料分组汇总）
     */
    @Select("<script>" +
            "SELECT CASE WHEN t.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "t.item_type as itemType, " +
            "SUM(CASE WHEN t.change_type = 'IN' THEN t.change_quantity ELSE 0 END) as inQty, " +
            "SUM(CASE WHEN t.change_type = 'OUT' THEN t.change_quantity ELSE 0 END) as outQty, " +
            "SUM(CASE WHEN t.change_type = 'ADJUST' THEN t.change_quantity ELSE 0 END) as adjustQty, " +
            "SUM(CASE WHEN t.change_type = 'OUT' THEN -t.change_quantity ELSE t.change_quantity END) as netQty, " +
            "COUNT(*) as transCount, " +
            "SUM(CASE WHEN t.anomaly_type IN ('ABNORMAL','REPEAT') THEN 1 ELSE 0 END) as abnormalCount " +
            "FROM biz_inventory_transaction t " +
            "LEFT JOIN biz_material m ON t.item_type = 'MATERIAL' AND t.item_id = m.id " +
            "LEFT JOIN biz_product p ON t.item_type = 'PRODUCT' AND t.item_id = p.id " +
            "WHERE t.deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND t.trans_time &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND t.trans_time &lt; DATE_ADD(#{endDate}, INTERVAL 1 DAY)</if> " +
            "<if test='itemType != null and itemType != \"\"'>AND t.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND t.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND t.warehouse_id = #{warehouseId}</if> " +
            "<if test='bizType != null and bizType != \"\"'>AND t.biz_type = #{bizType}</if> " +
            "<if test='operatorId != null'>AND t.operator_id = #{operatorId}</if> " +
            "GROUP BY t.item_type, t.item_id " +
            "ORDER BY transCount DESC" +
            "</script>")
    List<Map<String, Object>> getMovementReport(@Param("startDate") String startDate,
                                                 @Param("endDate") String endDate,
                                                 @Param("itemType") String itemType,
                                                 @Param("itemId") Long itemId,
                                                 @Param("warehouseId") Long warehouseId,
                                                 @Param("bizType") String bizType,
                                                 @Param("operatorId") Long operatorId);

    /**
     * 库存异动每日趋势
     */
    @Select("<script>" +
            "SELECT DATE_FORMAT(t.trans_time, '%m-%d') as date, " +
            "COALESCE(SUM(CASE WHEN t.change_type = 'IN' THEN t.change_quantity ELSE 0 END), 0) as inQty, " +
            "COALESCE(SUM(CASE WHEN t.change_type = 'OUT' THEN t.change_quantity ELSE 0 END), 0) as outQty, " +
            "COALESCE(SUM(CASE WHEN t.change_type = 'ADJUST' THEN t.change_quantity ELSE 0 END), 0) as adjustQty " +
            "FROM biz_inventory_transaction t " +
            "WHERE t.deleted = 0 AND t.trans_time &gt;= #{startDate} AND t.trans_time &lt; DATE_ADD(#{endDate}, INTERVAL 1 DAY) " +
            "<if test='itemType != null and itemType != \"\"'>AND t.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND t.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND t.warehouse_id = #{warehouseId}</if> " +
            "<if test='bizType != null and bizType != \"\"'>AND t.biz_type = #{bizType}</if> " +
            "<if test='operatorId != null'>AND t.operator_id = #{operatorId}</if> " +
            "GROUP BY DATE(t.trans_time) ORDER BY DATE(t.trans_time)" +
            "</script>")
    List<Map<String, Object>> getDailyMovement(@Param("startDate") String startDate,
                                                @Param("endDate") String endDate,
                                                @Param("itemType") String itemType,
                                                @Param("itemId") Long itemId,
                                                @Param("warehouseId") Long warehouseId,
                                                @Param("bizType") String bizType,
                                                @Param("operatorId") Long operatorId);
}
