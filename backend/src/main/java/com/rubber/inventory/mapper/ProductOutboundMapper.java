package com.rubber.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rubber.inventory.entity.ProductOutbound;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 产品出库Mapper
 */
@Mapper
public interface ProductOutboundMapper extends BaseMapper<ProductOutbound> {

    @Select("<script>" +
            "SELECT p.product_name as itemName, c.customer_name as customerName, " +
            "SUM(o.quantity) as quantity, SUM(o.total_amount) as amount, COUNT(*) as orderCount " +
            "FROM biz_product_outbound o " +
            "LEFT JOIN biz_product p ON o.product_id = p.id " +
            "LEFT JOIN biz_customer c ON o.customer_id = c.id " +
            "WHERE o.deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND o.outbound_date &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND o.outbound_date &lt;= #{endDate}</if> " +
            "<if test='customerId != null'>AND o.customer_id = #{customerId}</if> " +
            "<if test='warehouseId != null'>AND o.warehouse_id = #{warehouseId}</if> " +
            "<if test='productId != null'>AND o.product_id = #{productId}</if> " +
            "<if test='operatorId != null'>AND o.operator_id = #{operatorId}</if> " +
            "GROUP BY o.product_id, o.customer_id " +
            "ORDER BY amount DESC" +
            "</script>")
    List<Map<String, Object>> getSalesReport(@Param("startDate") String startDate,
                                              @Param("endDate") String endDate,
                                              @Param("customerId") Long customerId,
                                              @Param("warehouseId") Long warehouseId,
                                              @Param("productId") Long productId,
                                              @Param("operatorId") Long operatorId);

    @Select("<script>" +
            "SELECT p.product_name as itemName, " +
            "SUM(o.quantity) as quantity, SUM(o.total_amount) as amount, " +
            "SUM(o.quantity * COALESCE(i.avg_cost, 0)) as cost, " +
            "SUM(o.total_amount) - SUM(o.quantity * COALESCE(i.avg_cost, 0)) as profit, " +
            "CASE WHEN SUM(o.total_amount) > 0 THEN " +
            "(SUM(o.total_amount) - SUM(o.quantity * COALESCE(i.avg_cost, 0))) / SUM(o.total_amount) " +
            "ELSE 0 END as profitRate " +
            "FROM biz_product_outbound o " +
            "LEFT JOIN biz_product p ON o.product_id = p.id " +
            "LEFT JOIN biz_inventory i ON o.product_id = i.item_id AND i.item_type = 'PRODUCT' " +
            "WHERE o.deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND o.outbound_date &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND o.outbound_date &lt;= #{endDate}</if> " +
            "<if test='warehouseId != null'>AND o.warehouse_id = #{warehouseId}</if> " +
            "<if test='productId != null'>AND o.product_id = #{productId}</if> " +
            "<if test='operatorId != null'>AND o.operator_id = #{operatorId}</if> " +
            "GROUP BY o.product_id " +
            "ORDER BY profit DESC" +
            "</script>")
    List<Map<String, Object>> getProfitReport(@Param("startDate") String startDate,
                                               @Param("endDate") String endDate,
                                               @Param("warehouseId") Long warehouseId,
                                               @Param("productId") Long productId,
                                               @Param("operatorId") Long operatorId);

    @Select("<script>" +
            "SELECT DATE_FORMAT(outbound_date, '%m-%d') as date, COALESCE(SUM(total_amount), 0) as amount " +
            "FROM biz_product_outbound " +
            "WHERE deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND outbound_date &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND outbound_date &lt;= #{endDate}</if> " +
            "<if test='warehouseId != null'>AND warehouse_id = #{warehouseId}</if> " +
            "<if test='productId != null'>AND product_id = #{productId}</if> " +
            "<if test='operatorId != null'>AND operator_id = #{operatorId}</if> " +
            "GROUP BY outbound_date ORDER BY outbound_date" +
            "</script>")
    List<Map<String, Object>> getDailySalesAmount(@Param("startDate") String startDate,
                                                   @Param("endDate") String endDate,
                                                   @Param("warehouseId") Long warehouseId,
                                                   @Param("productId") Long productId,
                                                   @Param("operatorId") Long operatorId);

    @Select("<script>" +
            "SELECT DATE_FORMAT(outbound_date, '%m-%d') as date, " +
            "COALESCE(SUM(total_amount) - SUM(quantity * COALESCE((SELECT avg_cost FROM biz_inventory WHERE item_id = product_id AND item_type = 'PRODUCT' LIMIT 1), 0)), 0) as amount " +
            "FROM biz_product_outbound " +
            "WHERE deleted = 0 " +
            "<if test='startDate != null and startDate != \"\"'>AND outbound_date &gt;= #{startDate}</if> " +
            "<if test='endDate != null and endDate != \"\"'>AND outbound_date &lt;= #{endDate}</if> " +
            "<if test='warehouseId != null'>AND warehouse_id = #{warehouseId}</if> " +
            "<if test='productId != null'>AND product_id = #{productId}</if> " +
            "<if test='operatorId != null'>AND operator_id = #{operatorId}</if> " +
            "GROUP BY outbound_date ORDER BY outbound_date" +
            "</script>")
    List<Map<String, Object>> getDailyProfitAmount(@Param("startDate") String startDate,
                                                    @Param("endDate") String endDate,
                                                    @Param("warehouseId") Long warehouseId,
                                                    @Param("productId") Long productId,
                                                    @Param("operatorId") Long operatorId);
}
