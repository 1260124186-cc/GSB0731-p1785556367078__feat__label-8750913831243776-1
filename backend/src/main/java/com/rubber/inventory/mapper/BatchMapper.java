package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.Batch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface BatchMapper extends BaseMapper<Batch> {

    @Select("SELECT b.*, " +
            "CASE WHEN b.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "CASE WHEN b.item_type = 'MATERIAL' THEN m.material_code ELSE p.product_code END as itemCode, " +
            "w.warehouse_name as warehouseName, " +
            "s.supplier_name as supplierName, " +
            "c.customer_name as customerName " +
            "FROM biz_batch b " +
            "LEFT JOIN biz_material m ON b.item_type = 'MATERIAL' AND b.item_id = m.id " +
            "LEFT JOIN biz_product p ON b.item_type = 'PRODUCT' AND b.item_id = p.id " +
            "LEFT JOIN biz_warehouse w ON b.warehouse_id = w.id " +
            "LEFT JOIN biz_supplier s ON b.supplier_id = s.id " +
            "LEFT JOIN biz_customer c ON b.customer_id = c.id " +
            "WHERE b.deleted = 0 AND b.batch_no = #{batchNo}")
    Map<String, Object> selectBatchDetailByNo(@Param("batchNo") String batchNo);

    @Select("<script>" +
            "SELECT b.*, " +
            "CASE WHEN b.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "CASE WHEN b.item_type = 'MATERIAL' THEN m.material_code ELSE p.product_code END as itemCode, " +
            "w.warehouse_name as warehouseName, " +
            "s.supplier_name as supplierName " +
            "FROM biz_batch b " +
            "LEFT JOIN biz_material m ON b.item_type = 'MATERIAL' AND b.item_id = m.id " +
            "LEFT JOIN biz_product p ON b.item_type = 'PRODUCT' AND b.item_id = p.id " +
            "LEFT JOIN biz_warehouse w ON b.warehouse_id = w.id " +
            "LEFT JOIN biz_supplier s ON b.supplier_id = s.id " +
            "WHERE b.deleted = 0 " +
            "<if test='itemType != null and itemType != \"\"'>AND b.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND b.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND b.warehouse_id = #{warehouseId}</if> " +
            "<if test='batchStatus != null and batchStatus != \"\"'>AND b.batch_status = #{batchStatus}</if> " +
            "<if test='keyword != null and keyword != \"\"'>AND (b.batch_no LIKE CONCAT('%',#{keyword},'%') OR m.material_name LIKE CONCAT('%',#{keyword},'%') OR p.product_name LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY b.create_time DESC" +
            "</script>")
    List<Map<String, Object>> selectBatchList(@Param("itemType") String itemType,
                                               @Param("itemId") Long itemId,
                                               @Param("warehouseId") Long warehouseId,
                                               @Param("batchStatus") String batchStatus,
                                               @Param("keyword") String keyword);
}
