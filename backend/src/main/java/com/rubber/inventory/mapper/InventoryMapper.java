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
     * 查询指定仓库内某物料的库存合计
     */
    @Select("SELECT COALESCE(SUM(quantity), 0) FROM biz_inventory " +
            "WHERE item_type = #{itemType} AND item_id = #{itemId} AND warehouse_id = #{warehouseId} AND deleted = 0")
    BigDecimal selectTotalQuantityByWarehouse(@Param("itemType") String itemType,
                                              @Param("itemId") Long itemId,
                                              @Param("warehouseId") Long warehouseId);

    /**
     * 查询某物料有库存的仓库ID列表
     */
    @Select("SELECT DISTINCT warehouse_id FROM biz_inventory " +
            "WHERE item_type = #{itemType} AND item_id = #{itemId} AND deleted = 0")
    List<Long> selectWarehouseIdsByItem(@Param("itemType") String itemType, @Param("itemId") Long itemId);

    /**
     * 库存周转分析
     */
    @Select("SELECT " +
            "CASE WHEN i.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "i.item_type as itemType, " +
            "SUM(i.quantity) as quantity, " +
            "SUM(i.quantity * i.avg_cost) as amount, " +
            "1.0 as turnoverRate " +
            "FROM biz_inventory i " +
            "LEFT JOIN biz_material m ON i.item_type = 'MATERIAL' AND i.item_id = m.id " +
            "LEFT JOIN biz_product p ON i.item_type = 'PRODUCT' AND i.item_id = p.id " +
            "WHERE i.deleted = 0 AND i.quantity > 0 " +
            "GROUP BY i.item_type, i.item_id " +
            "ORDER BY amount DESC")
    List<Map<String, Object>> getTurnoverReport();
}
