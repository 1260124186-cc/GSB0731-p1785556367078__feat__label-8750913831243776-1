package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 库存Mapper
 */
@Mapper
public interface InventoryMapper extends BaseMapper<Inventory> {

    /**
     * 查询原料库存汇总
     */
    @Select("SELECT i.item_id, m.material_name as item_name, m.unit, " +
            "SUM(i.quantity) as total_quantity, AVG(i.avg_cost) as avg_cost " +
            "FROM biz_inventory i " +
            "LEFT JOIN biz_material m ON i.item_id = m.id " +
            "WHERE i.item_type = 'MATERIAL' AND i.deleted = 0 " +
            "GROUP BY i.item_id, m.material_name, m.unit")
    List<Map<String, Object>> selectMaterialInventorySummary();

    /**
     * 查询产品库存汇总
     */
    @Select("SELECT i.item_id, p.product_name as item_name, p.unit, " +
            "SUM(i.quantity) as total_quantity, AVG(i.avg_cost) as avg_cost " +
            "FROM biz_inventory i " +
            "LEFT JOIN biz_product p ON i.item_id = p.id " +
            "WHERE i.item_type = 'PRODUCT' AND i.deleted = 0 " +
            "GROUP BY i.item_id, p.product_name, p.unit")
    List<Map<String, Object>> selectProductInventorySummary();

    /**
     * 根据物料信息查询库存
     */
    @Select("SELECT * FROM biz_inventory " +
            "WHERE item_type = #{itemType} AND item_id = #{itemId} " +
            "AND warehouse_id = #{warehouseId} AND batch_no = #{batchNo} AND deleted = 0 " +
            "LIMIT 1")
    Inventory selectByItemInfo(@Param("itemType") String itemType,
                               @Param("itemId") Long itemId,
                               @Param("warehouseId") Long warehouseId,
                               @Param("batchNo") String batchNo);

    /**
     * 查询物料总库存
     */
    @Select("SELECT COALESCE(SUM(quantity), 0) FROM biz_inventory " +
            "WHERE item_type = #{itemType} AND item_id = #{itemId} AND deleted = 0")
    BigDecimal selectTotalQuantity(@Param("itemType") String itemType, @Param("itemId") Long itemId);

    /**
     * 按批次号汇总实际库存（所有仓库）
     */
    @Select("SELECT COALESCE(SUM(quantity), 0) FROM biz_inventory " +
            "WHERE batch_no = #{batchNo} AND deleted = 0")
    BigDecimal sumQuantityByBatchNo(@Param("batchNo") String batchNo);

    /**
     * 按批次号和仓库汇总实际库存
     */
    @Select("SELECT COALESCE(SUM(quantity), 0) FROM biz_inventory " +
            "WHERE batch_no = #{batchNo} AND warehouse_id = #{warehouseId} AND deleted = 0")
    BigDecimal sumQuantityByBatchNoAndWarehouse(@Param("batchNo") String batchNo,
                                                  @Param("warehouseId") Long warehouseId);

    /**
     * 库存周转分析
     */
    @Select("<script>" +
            "SELECT " +
            "CASE WHEN i.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "i.item_type as itemType, " +
            "SUM(i.quantity) as quantity, " +
            "SUM(i.quantity * i.avg_cost) as amount, " +
            "1.0 as turnoverRate " +
            "FROM biz_inventory i " +
            "LEFT JOIN biz_material m ON i.item_type = 'MATERIAL' AND i.item_id = m.id " +
            "LEFT JOIN biz_product p ON i.item_type = 'PRODUCT' AND i.item_id = p.id " +
            "WHERE i.deleted = 0 AND i.quantity > 0 " +
            "<if test='warehouseId != null'>AND i.warehouse_id = #{warehouseId}</if> " +
            "<if test='itemType != null and itemType != \"\"'>AND i.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND i.item_id = #{itemId}</if> " +
            "GROUP BY i.item_type, i.item_id " +
            "ORDER BY amount DESC" +
            "</script>")
    List<Map<String, Object>> getTurnoverReport(@Param("warehouseId") Long warehouseId,
                                                 @Param("itemType") String itemType,
                                                 @Param("itemId") Long itemId);
}
