package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.Batch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 批次档案Mapper
 */
@Mapper
public interface BatchMapper extends BaseMapper<Batch> {

    /**
     * 根据批次号+物料查询批次档案
     */
    @Select("SELECT * FROM biz_batch " +
            "WHERE batch_no = #{batchNo} AND item_type = #{itemType} AND item_id = #{itemId} AND deleted = 0 " +
            "LIMIT 1")
    Batch selectByBatchInfo(@Param("batchNo") String batchNo,
                            @Param("itemType") String itemType,
                            @Param("itemId") Long itemId);

    /**
     * 查询某物料的所有批次分布
     */
    @Select("<script>" +
            "SELECT b.*, w.warehouse_name as warehouseName " +
            "FROM biz_batch b " +
            "LEFT JOIN biz_warehouse w ON b.warehouse_id = w.id " +
            "WHERE b.deleted = 0 " +
            "<if test='itemType != null and itemType != \"\"'>AND b.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND b.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND b.warehouse_id = #{warehouseId}</if> " +
            "<if test='batchStatus != null and batchStatus != \"\"'>AND b.batch_status = #{batchStatus}</if> " +
            "<if test='supplierId != null'>AND b.supplier_id = #{supplierId}</if> " +
            "ORDER BY b.first_in_time DESC" +
            "</script>")
    List<Batch> selectBatchDistribution(@Param("itemType") String itemType,
                                        @Param("itemId") Long itemId,
                                        @Param("warehouseId") Long warehouseId,
                                        @Param("batchStatus") String batchStatus,
                                        @Param("supplierId") Long supplierId);
}
