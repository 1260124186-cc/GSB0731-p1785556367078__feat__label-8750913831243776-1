package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.rubber.inventory.entity.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

    /**
     * 带筛选条件的库存分页查询（支持时间范围、供应商、批次状态，通过批次表关联）
     */
    @Select("<script>" +
            "SELECT i.* FROM biz_inventory i " +
            "<if test='supplierId != null or batchStatus != null'>" +
            " LEFT JOIN biz_batch b ON i.batch_no = b.batch_no AND i.item_type = b.item_type AND i.item_id = b.item_id AND b.deleted = 0" +
            "</if>" +
            "WHERE i.deleted = 0 AND i.quantity > 0 " +
            "<if test='itemType != null and itemType != \"\"'>AND i.item_type = #{itemType}</if> " +
            "<if test='warehouseId != null'>AND i.warehouse_id = #{warehouseId}</if> " +
            "<if test='itemId != null'>AND i.item_id = #{itemId}</if> " +
            "<if test='batchNo != null and batchNo != \"\"'>AND i.batch_no = #{batchNo}</if> " +
            "<if test='startTime != null'>AND i.update_time &gt;= #{startTime}</if> " +
            "<if test='endTime != null'>AND i.update_time &lt;= #{endTime}</if> " +
            "<if test='supplierId != null'>AND b.supplier_id = #{supplierId}</if> " +
            "<if test='batchStatus != null and batchStatus != \"\"'>AND b.batch_status = #{batchStatus}</if> " +
            "<if test='keyword != null and keyword != \"\"'>AND (i.batch_no LIKE CONCAT('%',#{keyword},'%') OR i.storage_location LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY i.update_time DESC" +
            "</script>")
    IPage<Inventory> selectInventoryPage(IPage<Inventory> page,
                                         @Param("itemType") String itemType,
                                         @Param("warehouseId") Long warehouseId,
                                         @Param("itemId") Long itemId,
                                         @Param("batchNo") String batchNo,
                                         @Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime,
                                         @Param("supplierId") Long supplierId,
                                         @Param("batchStatus") String batchStatus,
                                         @Param("keyword") String keyword);
}
