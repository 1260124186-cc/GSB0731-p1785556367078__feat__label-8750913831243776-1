package com.rubber.inventory.service;

import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.vo.InventoryAlertRecordVO;
import com.rubber.inventory.vo.InventoryAlertVO;

import java.util.List;

/**
 * 库存预警Service
 */
public interface InventoryAlertService {

    /**
     * 分页查询库存预警
     */
    PageResult<InventoryAlertVO> page(QueryDTO queryDTO, String alertType, Integer isHandled,
                                      String alertLevel, String alertSource);

    /**
     * 查询导出用的预警列表（不分页，按预警时间倒序，最多5000条）
     */
    List<InventoryAlertVO> listForExport(QueryDTO queryDTO, String alertType, Integer isHandled,
                                         String alertLevel, String alertSource);
    /**
     * 处理预警（更新预警状态并写入处理记录）
     */
    void handle(Long id, String handleRemark, Long handlerId);

    /**
     * 查询预警的处理记录
     */
    List<InventoryAlertRecordVO> listRecords(Long alertId);

    /**
     * 手动触发一次全量预警检测（来源为 MANUAL）
     */
    void triggerCheck();
}
