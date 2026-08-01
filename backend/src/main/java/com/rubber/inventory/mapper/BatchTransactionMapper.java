package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.rubber.inventory.entity.BatchTransaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface BatchTransactionMapper extends BaseMapper<BatchTransaction> {

    String FILTER_CONDITIONS =
            "<if test='itemType != null and itemType != \"\"'>AND t.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND t.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND t.warehouse_id = #{warehouseId}</if> " +
            "<if test='operatorId != null'>AND t.operator_id = #{operatorId}</if> " +
            "<if test='startTime != null'>AND t.transaction_time &gt;= #{startTime}</if> " +
            "<if test='endTime != null'>AND t.transaction_time &lt;= #{endTime}</if> ";

    @Select("<script>" +
            "SELECT t.*, " +
            "CASE WHEN t.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "CASE WHEN t.item_type = 'MATERIAL' THEN m.material_code ELSE p.product_code END as itemCode, " +
            "w.warehouse_name as warehouseName, " +
            "u.real_name as operatorName " +
            "FROM biz_batch_transaction t " +
            "LEFT JOIN biz_material m ON t.item_type = 'MATERIAL' AND t.item_id = m.id " +
            "LEFT JOIN biz_product p ON t.item_type = 'PRODUCT' AND t.item_id = p.id " +
            "LEFT JOIN biz_warehouse w ON t.warehouse_id = w.id " +
            "LEFT JOIN sys_user u ON t.operator_id = u.id " +
            "WHERE t.deleted = 0 " +
            "<if test='itemType != null and itemType != \"\"'>AND t.item_type = #{itemType}</if> " +
            "<if test='itemId != null'>AND t.item_id = #{itemId}</if> " +
            "<if test='warehouseId != null'>AND t.warehouse_id = #{warehouseId}</if> " +
            "<if test='transactionType != null and transactionType != \"\"'>AND t.transaction_type = #{transactionType}</if> " +
            "<if test='direction != null and direction != \"\"'>AND t.direction = #{direction}</if> " +
            "<if test='operatorId != null'>AND t.operator_id = #{operatorId}</if> " +
            "<if test='batchNo != null and batchNo != \"\"'>AND t.batch_no = #{batchNo}</if> " +
            "<if test='isAbnormal != null'>AND t.is_abnormal = #{isAbnormal}</if> " +
            "<if test='startTime != null'>AND t.transaction_time &gt;= #{startTime}</if> " +
            "<if test='endTime != null'>AND t.transaction_time &lt;= #{endTime}</if> " +
            "<if test='keyword != null and keyword != \"\"'>AND (t.batch_no LIKE CONCAT('%',#{keyword},'%') OR t.source_no LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY t.transaction_time DESC" +
            "</script>")
    IPage<Map<String, Object>> selectTransactionPage(IPage<?> page,
                                                      @Param("itemType") String itemType,
                                                      @Param("itemId") Long itemId,
                                                      @Param("warehouseId") Long warehouseId,
                                                      @Param("transactionType") String transactionType,
                                                      @Param("direction") String direction,
                                                      @Param("operatorId") Long operatorId,
                                                      @Param("batchNo") String batchNo,
                                                      @Param("isAbnormal") Integer isAbnormal,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("endTime") LocalDateTime endTime,
                                                      @Param("keyword") String keyword);

    @Select("SELECT t.*, " +
            "CASE WHEN t.item_type = 'MATERIAL' THEN m.material_name ELSE p.product_name END as itemName, " +
            "w.warehouse_name as warehouseName " +
            "FROM biz_batch_transaction t " +
            "LEFT JOIN biz_material m ON t.item_type = 'MATERIAL' AND t.item_id = m.id " +
            "LEFT JOIN biz_product p ON t.item_type = 'PRODUCT' AND t.item_id = p.id " +
            "LEFT JOIN biz_warehouse w ON t.warehouse_id = w.id " +
            "WHERE t.deleted = 0 AND t.batch_no = #{batchNo} " +
            "ORDER BY t.transaction_time ASC")
    List<Map<String, Object>> selectByBatchNo(@Param("batchNo") String batchNo);

    @Select("<script>" +
            "SELECT DATE_FORMAT(t.transaction_time, '%Y-%m-%d') as date, " +
            "SUM(CASE WHEN t.direction = 'IN' THEN t.quantity ELSE 0 END) as inQuantity, " +
            "SUM(CASE WHEN t.direction = 'OUT' THEN t.quantity ELSE 0 END) as outQuantity, " +
            "COUNT(*) as transactionCount " +
            "FROM biz_batch_transaction t " +
            "WHERE t.deleted = 0 " +
            FILTER_CONDITIONS +
            "GROUP BY DATE_FORMAT(t.transaction_time, '%Y-%m-%d') " +
            "ORDER BY date ASC" +
            "</script>")
    List<Map<String, Object>> selectDailyTrend(@Param("itemType") String itemType,
                                                @Param("itemId") Long itemId,
                                                @Param("warehouseId") Long warehouseId,
                                                @Param("operatorId") Long operatorId,
                                                @Param("startTime") LocalDateTime startTime,
                                                @Param("endTime") LocalDateTime endTime);

    @Select("<script>" +
            "SELECT t.transaction_type as transactionType, " +
            "t.direction as direction, " +
            "COUNT(*) as count, " +
            "SUM(t.quantity) as totalQuantity " +
            "FROM biz_batch_transaction t " +
            "WHERE t.deleted = 0 " +
            FILTER_CONDITIONS +
            "GROUP BY t.transaction_type, t.direction " +
            "ORDER BY count DESC" +
            "</script>")
    List<Map<String, Object>> selectTypeDistribution(@Param("itemType") String itemType,
                                                      @Param("itemId") Long itemId,
                                                      @Param("warehouseId") Long warehouseId,
                                                      @Param("operatorId") Long operatorId,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("endTime") LocalDateTime endTime);

    @Select("<script>" +
            "SELECT COUNT(*) FROM biz_batch_transaction t WHERE t.deleted = 0 AND t.is_abnormal = 1 " +
            FILTER_CONDITIONS +
            "</script>")
    int countAbnormalByFilter(@Param("itemType") String itemType,
                               @Param("itemId") Long itemId,
                               @Param("warehouseId") Long warehouseId,
                               @Param("operatorId") Long operatorId,
                               @Param("startTime") LocalDateTime startTime,
                               @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COUNT(*) FROM biz_batch_transaction WHERE deleted = 0 AND is_abnormal = 1")
    int countAbnormal();

    @Select("SELECT COUNT(*) FROM biz_batch_transaction WHERE deleted = 0 AND is_abnormal = 1 " +
            "AND transaction_time >= #{startTime} AND transaction_time <= #{endTime}")
    int countAbnormalByTimeRange(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
}
