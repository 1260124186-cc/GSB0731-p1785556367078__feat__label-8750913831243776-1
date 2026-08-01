package com.rubber.inventory.service;

import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.dto.AlertHandleDTO;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.vo.InventoryAlertRecordVO;
import com.rubber.inventory.vo.InventoryAlertVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存预警Service接口
 */
public interface InventoryAlertService {

    /**
     * 分页查询预警
     */
    PageResult<InventoryAlertVO> page(QueryDTO queryDTO, String alertType, String alertLevel,
                                      Integer isHandled, String handleStatus);

    /**
     * 查询预警列表（用于导出）
     */
    List<InventoryAlertVO> list(QueryDTO queryDTO, String alertType, String alertLevel,
                                Integer isHandled, String handleStatus);

    /**
     * 处理预警：状态流转 + 写处理记录 + 同步 is_handled
     */
    void handle(Long id, AlertHandleDTO dto, Long userId);

    /**
     * 查询某预警的处理记录
     */
    List<InventoryAlertRecordVO> listRecords(Long alertId);

    /**
     * 创建/去重预警（供定时任务与实时触发复用）
     */
    void createAlert(Long inventoryId, String itemType, Long itemId, Long warehouseId, String batchNo,
                     String alertType, String alertSource, String alertLevel, String triggerCondition,
                     BigDecimal currentStock, BigDecimal threshold, String message);

    /**
     * 实时预警检查：库存变动后判定阈值/临期
     */
    void realtimeCheck(String itemType, Long itemId, Long warehouseId);
}
