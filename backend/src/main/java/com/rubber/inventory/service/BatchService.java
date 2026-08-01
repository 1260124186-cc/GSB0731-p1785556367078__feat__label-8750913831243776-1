package com.rubber.inventory.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.Batch;
import com.rubber.inventory.vo.BatchTraceVO;
import com.rubber.inventory.vo.BatchVO;

import java.util.List;

/**
 * 批次Service接口
 */
public interface BatchService extends IService<Batch> {

    /**
     * 分页查询批次档案
     */
    PageResult<BatchVO> page(QueryDTO queryDTO);

    /**
     * 获取批次详情
     */
    BatchVO getDetail(Long id);

    /**
     * 查询物料的批次分布
     */
    List<BatchVO> listByItem(String itemType, Long itemId, Long warehouseId, String batchStatus, Long supplierId);

    /**
     * 获取批次追踪链路（入库/出库/调整/预警/库存分布）
     */
    BatchTraceVO getTrace(String batchNo, String itemType, Long itemId);

    /**
     * 入库时登记/更新批次档案
     */
    Batch registerInbound(String itemType, Long itemId, String batchNo, Long warehouseId,
                          String storageLocation, java.math.BigDecimal quantity,
                          java.math.BigDecimal unitPrice, Long supplierId,
                          Integer shelfLifeDays, Long sourceEntryId, String sourceEntryNo,
                          java.time.LocalDate productionDate, java.time.LocalDate expiryDate,
                          String remark);

    /**
     * 出库/扣减时更新批次累计数量与状态
     */
    void registerOutbound(String itemType, Long itemId, String batchNo,
                          java.math.BigDecimal quantity);

    /**
     * 刷新批次状态（正常/耗尽/过期/冻结）
     */
    void refreshBatchStatus(Batch batch);

    /**
     * 冻结/解冻批次
     */
    void updateStatus(Long id, String batchStatus);
}
