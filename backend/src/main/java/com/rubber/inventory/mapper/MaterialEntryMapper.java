package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.MaterialEntry;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 原料入库Mapper
 */
@Mapper
public interface MaterialEntryMapper extends BaseMapper<MaterialEntry> {

    @Select("<script>" +
            "SELECT m.material_name as itemName, s.supplier_name as supplierName, " +
            "SUM(e.quantity) as quantity, SUM(e.total_amount) as amount, COUNT(*) as orderCount " +
            "FROM biz_material_entry e " +
            "LEFT JOIN biz_material m ON e.material_id = m.id " +
            "LEFT JOIN biz_supplier s ON e.supplier_id = s.id " +
            "WHERE e.deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND e.entry_date &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND e.entry_date &lt;= #{endDate}</if> " +
            "<if test='supplierId != null'>AND e.supplier_id = #{supplierId}</if> " +
            "<if test='warehouseId != null'>AND e.warehouse_id = #{warehouseId}</if> " +
            "<if test='materialId != null'>AND e.material_id = #{materialId}</if> " +
            "<if test='operatorId != null'>AND e.operator_id = #{operatorId}</if> " +
            "GROUP BY e.material_id, e.supplier_id " +
            "ORDER BY amount DESC" +
            "</script>")
    List<Map<String, Object>> getPurchaseReport(@Param("startDate") String startDate,
                                                 @Param("endDate") String endDate,
                                                 @Param("supplierId") Long supplierId,
                                                 @Param("warehouseId") Long warehouseId,
                                                 @Param("materialId") Long materialId,
                                                 @Param("operatorId") Long operatorId);

    @Select("<script>" +
            "SELECT DATE_FORMAT(entry_date, '%m-%d') as date, COALESCE(SUM(total_amount), 0) as amount " +
            "FROM biz_material_entry " +
            "WHERE deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND entry_date &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND entry_date &lt;= #{endDate}</if> " +
            "<if test='warehouseId != null'>AND warehouse_id = #{warehouseId}</if> " +
            "<if test='materialId != null'>AND material_id = #{materialId}</if> " +
            "<if test='operatorId != null'>AND operator_id = #{operatorId}</if> " +
            "GROUP BY entry_date ORDER BY entry_date" +
            "</script>")
    List<Map<String, Object>> getDailyPurchaseAmount(@Param("startDate") String startDate,
                                                      @Param("endDate") String endDate,
                                                      @Param("warehouseId") Long warehouseId,
                                                      @Param("materialId") Long materialId,
                                                      @Param("operatorId") Long operatorId);
}
