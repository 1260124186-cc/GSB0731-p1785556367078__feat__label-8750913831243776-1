package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.Inventory;
import com.rubber.inventory.entity.InventoryMovement;
import com.rubber.inventory.vo.InventoryMovementVO;
import com.rubber.inventory.vo.MovementAnalysisVO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存异动Service接口
 */
public interface InventoryMovementService extends IService<InventoryMovement> {

    /**
     * 分页查询异动流水
     */
    PageResult<InventoryMovementVO> page(QueryDTO queryDTO);

    /**
     * 记录一条库存异动（含异常/重复检测）
     *
     * @param inventory       受影响的库存记录（变动后状态）
     * @param beforeQuantity  变动前库存
     * @param direction       方向 IN/OUT
     * @param bizType         业务类型
     * @param changeType      异动性质（若为null则自动检测）
     * @param quantity        变动数量（正数）
     * @param unitPrice       单价
     * @param relatedBillType 关联单据类型
     * @param relatedBillId   关联单据ID
     * @param relatedBillNo   关联单据号
     * @param operatorId      操作人ID
     * @param remark          备注
     * @return 已保存的异动记录
     */
    InventoryMovement recordMovement(Inventory inventory,
                                     BigDecimal beforeQuantity,
                                     String direction,
                                     String bizType,
                                     String changeType,
                                     BigDecimal quantity,
                                     BigDecimal unitPrice,
                                     String relatedBillType,
                                     Long relatedBillId,
                                     String relatedBillNo,
                                     Long operatorId,
                                     String remark);

    /**
     * 按批次查询异动（追踪链路）
     */
    List<InventoryMovementVO> listByBatch(String batchNo, String itemType, Long itemId);

    /**
     * 按关联单据查询异动
     */
    List<InventoryMovementVO> listByRelatedBill(String billType, Long billId);

    /**
     * 异动分析
     */
    MovementAnalysisVO analysis(QueryDTO queryDTO);

    /**
     * 按日趋势
     */
    List<java.util.Map<String, Object>> trend(LocalDateTime startTime, LocalDateTime endTime,
                                              String itemType, Long warehouseId);

    /**
     * 查询出现过的操作人列表（下拉筛选）
     */
    List<java.util.Map<String, Object>> listOperators();

    /**
     * 生成异动单号
     */
    String generateMovementNo();
}
