package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.InventoryMovement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 库存异动流水Mapper
 */
@Mapper
public interface InventoryMovementMapper extends BaseMapper<InventoryMovement> {

    String WHERE_CLAUSE = "<if test='itemType != null and itemType != \"\"'>AND m.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND m.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND m.warehouse_id = #{warehouseId}</if> " +
            "<if test='batchNo != null and batchNo != \"\"'>AND m.batch_no = #{batchNo}</if> " +
            "<if test='bizType != null and bizType != \"\"'>AND m.biz_type = #{bizType}</if> " +
            "<if test='changeType != null and changeType != \"\"'>AND m.change_type = #{changeType}</if> " +
            "<if test='operatorId != null'>AND m.operator_id = #{operatorId}</if> " +
            "<if test='supplierId != null'>AND EXISTS (SELECT 1 FROM biz_batch b WHERE b.batch_no = m.batch_no AND b.item_type = m.item_type AND b.item_id = m.item_id AND b.deleted = 0 AND b.supplier_id = #{supplierId})</if> " +
            "<if test='batchStatus != null and batchStatus != \"\"'>AND EXISTS (SELECT 1 FROM biz_batch b WHERE b.batch_no = m.batch_no AND b.item_type = m.item_type AND b.item_id = m.item_id AND b.deleted = 0 AND b.batch_status = #{batchStatus})</if>";

    String TIME_CLAUSE = "<if test='startTime != null'>AND m.occurrence_time &gt;= #{startTime}</if> " +
            "<if test='endTime != null'>AND m.occurrence_time &lt;= #{endTime}</if> ";

    /**
     * 异动趋势统计（按日聚合，区分方向）
     */
    @Select("<script>" +
            "SELECT DATE_FORMAT(m.occurrence_time, '%Y-%m-%d') as date, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'IN' THEN m.quantity ELSE 0 END), 0) as inQuantity, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'OUT' THEN m.quantity ELSE 0 END), 0) as outQuantity, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'IN' THEN m.total_amount ELSE 0 END), 0) as inAmount, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'OUT' THEN m.total_amount ELSE 0 END), 0) as outAmount, " +
            "COUNT(*) as movementCount " +
            "FROM biz_inventory_movement m WHERE m.deleted = 0 " +
            TIME_CLAUSE + WHERE_CLAUSE + " " +
            "GROUP BY DATE_FORMAT(m.occurrence_time, '%Y-%m-%d') ORDER BY date" +
            "</script>")
    List<Map<String, Object>> selectMovementTrend(@Param("startTime") LocalDateTime startTime,
                                                   @Param("endTime") LocalDateTime endTime,
                                                   @Param("itemType") String itemType,
                                                   @Param("itemId") Long itemId,
                                                   @Param("warehouseId") Long warehouseId,
                                                   @Param("batchNo") String batchNo,
                                                   @Param("bizType") String bizType,
                                                   @Param("changeType") String changeType,
                                                   @Param("operatorId") Long operatorId,
                                                   @Param("supplierId") Long supplierId,
                                                   @Param("batchStatus") String batchStatus);

    /**
     * 按业务类型统计异动
     */
    @Select("<script>" +
            "SELECT m.biz_type as bizType, m.change_type as changeType, m.direction, " +
            "COUNT(*) as count, SUM(m.quantity) as quantity, SUM(m.total_amount) as amount " +
            "FROM biz_inventory_movement m WHERE m.deleted = 0 " +
            TIME_CLAUSE + WHERE_CLAUSE + " " +
            "GROUP BY m.biz_type, m.change_type, m.direction ORDER BY count DESC" +
            "</script>")
    List<Map<String, Object>> selectByBizType(@Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime,
                                              @Param("itemType") String itemType,
                                              @Param("itemId") Long itemId,
                                              @Param("warehouseId") Long warehouseId,
                                              @Param("batchNo") String batchNo,
                                              @Param("bizType") String bizType,
                                              @Param("changeType") String changeType,
                                              @Param("operatorId") Long operatorId,
                                              @Param("supplierId") Long supplierId,
                                              @Param("batchStatus") String batchStatus);

    /**
     * 按物料统计异动
     */
    @Select("<script>" +
            "SELECT m.item_type as itemType, m.item_id as itemId, m.item_code as itemCode, m.item_name as itemName, m.specification, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'IN' THEN m.quantity ELSE 0 END), 0) as inQuantity, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'OUT' THEN m.quantity ELSE 0 END), 0) as outQuantity, " +
            "COUNT(*) as movementCount " +
            "FROM biz_inventory_movement m WHERE m.deleted = 0 " +
            TIME_CLAUSE + WHERE_CLAUSE + " " +
            "GROUP BY m.item_type, m.item_id, m.item_code, m.item_name, m.specification " +
            "ORDER BY movementCount DESC" +
            "</script>")
    List<Map<String, Object>> selectByItem(@Param("startTime") LocalDateTime startTime,
                                           @Param("endTime") LocalDateTime endTime,
                                           @Param("itemType") String itemType,
                                           @Param("itemId") Long itemId,
                                           @Param("warehouseId") Long warehouseId,
                                           @Param("batchNo") String batchNo,
                                           @Param("bizType") String bizType,
                                           @Param("changeType") String changeType,
                                           @Param("operatorId") Long operatorId,
                                           @Param("supplierId") Long supplierId,
                                           @Param("batchStatus") String batchStatus);

    /**
     * 按仓库统计异动
     */
    @Select("<script>" +
            "SELECT m.warehouse_id as warehouseId, m.warehouse_name as warehouseName, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'IN' THEN m.quantity ELSE 0 END), 0) as inQuantity, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'OUT' THEN m.quantity ELSE 0 END), 0) as outQuantity, " +
            "COUNT(*) as movementCount " +
            "FROM biz_inventory_movement m WHERE m.deleted = 0 " +
            TIME_CLAUSE + WHERE_CLAUSE + " " +
            "GROUP BY m.warehouse_id, m.warehouse_name ORDER BY movementCount DESC" +
            "</script>")
    List<Map<String, Object>> selectByWarehouse(@Param("startTime") LocalDateTime startTime,
                                                @Param("endTime") LocalDateTime endTime,
                                                @Param("itemType") String itemType,
                                                @Param("itemId") Long itemId,
                                                @Param("warehouseId") Long warehouseId,
                                                @Param("batchNo") String batchNo,
                                                @Param("bizType") String bizType,
                                                @Param("changeType") String changeType,
                                                @Param("operatorId") Long operatorId,
                                                @Param("supplierId") Long supplierId,
                                                @Param("batchStatus") String batchStatus);

    /**
     * 按操作人统计异动
     */
    @Select("<script>" +
            "SELECT m.operator_id as operatorId, m.operator_name as operatorName, " +
            "COUNT(*) as count, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'IN' THEN m.quantity ELSE 0 END), 0) as inQuantity, " +
            "COALESCE(SUM(CASE WHEN m.direction = 'OUT' THEN m.quantity ELSE 0 END), 0) as outQuantity, " +
            "SUM(m.quantity) as quantity " +
            "FROM biz_inventory_movement m WHERE m.deleted = 0 AND m.operator_id IS NOT NULL " +
            TIME_CLAUSE + WHERE_CLAUSE + " " +
            "GROUP BY m.operator_id, m.operator_name ORDER BY count DESC" +
            "</script>")
    List<Map<String, Object>> selectByOperator(@Param("startTime") LocalDateTime startTime,
                                               @Param("endTime") LocalDateTime endTime,
                                               @Param("itemType") String itemType,
                                               @Param("itemId") Long itemId,
                                               @Param("warehouseId") Long warehouseId,
                                               @Param("batchNo") String batchNo,
                                               @Param("bizType") String bizType,
                                               @Param("changeType") String changeType,
                                               @Param("operatorId") Long operatorId,
                                               @Param("supplierId") Long supplierId,
                                               @Param("batchStatus") String batchStatus);

    /**
     * 查询出现过的操作人列表（用于下拉筛选）
     */
    @Select("SELECT DISTINCT operator_id as operatorId, operator_name as operatorName " +
            "FROM biz_inventory_movement WHERE deleted = 0 AND operator_id IS NOT NULL " +
            "ORDER BY operator_name")
    List<Map<String, Object>> listOperators();

    /**
     * 异常/重复异动统计
     */
    @Select("<script>" +
            "SELECT m.change_type as changeType, COUNT(*) as count " +
            "FROM biz_inventory_movement m WHERE m.deleted = 0 AND m.change_type IN ('ABNORMAL','DUPLICATE') " +
            TIME_CLAUSE + WHERE_CLAUSE + " " +
            "GROUP BY m.change_type" +
            "</script>")
    List<Map<String, Object>> countAbnormal(@Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime,
                                            @Param("itemType") String itemType,
                                            @Param("itemId") Long itemId,
                                            @Param("warehouseId") Long warehouseId,
                                            @Param("batchNo") String batchNo,
                                            @Param("bizType") String bizType,
                                            @Param("changeType") String changeType,
                                            @Param("operatorId") Long operatorId,
                                            @Param("supplierId") Long supplierId,
                                            @Param("batchStatus") String batchStatus);

    /**
     * 查询指定时间窗口内是否存在相同物料/数量/业务类型的异动（重复操作判定）
     */
    @Select("SELECT COUNT(*) FROM biz_inventory_movement " +
            "WHERE item_type = #{itemType} AND item_id = #{itemId} AND warehouse_id = #{warehouseId} " +
            "AND biz_type = #{bizType} AND quantity = #{quantity} AND direction = #{direction} " +
            "AND deleted = 0 AND occurrence_time &gt;= #{since}")
    long countRecentDuplicate(@Param("itemType") String itemType,
                              @Param("itemId") Long itemId,
                              @Param("warehouseId") Long warehouseId,
                              @Param("bizType") String bizType,
                              @Param("direction") String direction,
                              @Param("quantity") BigDecimal quantity,
                              @Param("since") LocalDateTime since);

    /**
     * 按批次查询异动流水（追踪链路）
     */
    @Select("SELECT * FROM biz_inventory_movement " +
            "WHERE batch_no = #{batchNo} AND item_type = #{itemType} AND item_id = #{itemId} AND deleted = 0 " +
            "ORDER BY occurrence_time ASC")
    List<InventoryMovement> selectByBatch(@Param("batchNo") String batchNo,
                                          @Param("itemType") String itemType,
                                          @Param("itemId") Long itemId);

    /**
     * 按关联单据查询异动
     */
    @Select("SELECT * FROM biz_inventory_movement " +
            "WHERE related_bill_type = #{billType} AND related_bill_id = #{billId} AND deleted = 0 " +
            "ORDER BY occurrence_time ASC")
    List<InventoryMovement> selectByRelatedBill(@Param("billType") String billType,
                                                @Param("billId") Long billId);

    /**
     * 统计异动总数
     */
    @Select("SELECT COUNT(*) FROM biz_inventory_movement WHERE deleted = 0")
    long countAll();
}
